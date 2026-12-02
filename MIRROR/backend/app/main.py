"""MIRROR 1.0 API — initial development backend."""
from __future__ import annotations

import asyncio
import json
import secrets
import sqlite3
import time
from pathlib import Path
from typing import Literal
from uuid import uuid4

import httpx
from fastapi import Depends, FastAPI, Header, HTTPException\nfrom fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field
from pydantic_settings import BaseSettings, SettingsConfigDict

from .agents import AGENTS, SPECIALISTS


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", extra="ignore")
    mirror_access_token: str
    llm_api_base: str = "https://api.openai.com/v1"
    llm_api_key: str
    llm_model: str
    llm_timeout_seconds: float = 60
    mirror_db_path: str = "./mirror.db"


settings = Settings()
app = FastAPI(title="MIRROR API", version="0.1.0")\napp.add_middleware(\n    CORSMiddleware,\n    allow_origins=["*"],\n    allow_credentials=False,\n    allow_methods=["GET", "POST", "OPTIONS"],\n    allow_headers=["Authorization", "Content-Type"],\n)
DB_PATH = Path(settings.mirror_db_path)


def db() -> sqlite3.Connection:
    conn = sqlite3.connect(DB_PATH)
    conn.row_factory = sqlite3.Row
    return conn


def init_db() -> None:
    DB_PATH.parent.mkdir(parents=True, exist_ok=True)
    with db() as conn:
        conn.execute("""
            CREATE TABLE IF NOT EXISTS messages (
                id TEXT PRIMARY KEY,
                conversation_id TEXT NOT NULL,
                role TEXT NOT NULL,
                content TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
        """)
        conn.execute("""
            CREATE INDEX IF NOT EXISTS idx_messages_conversation
            ON messages(conversation_id, created_at)
        """)


@app.on_event("startup")
def startup() -> None:
    init_db()


async def authorize(authorization: str | None = Header(default=None)) -> None:
    expected = f"Bearer {settings.mirror_access_token}"
    if not authorization or not secrets.compare_digest(authorization, expected):
        raise HTTPException(status_code=401, detail="Unauthorized")


class ChatRequest(BaseModel):
    message: str = Field(min_length=1, max_length=12000)
    conversation_id: str | None = Field(default=None, max_length=80)
    mode: Literal["quick", "full"] = "quick"


class ChatResponse(BaseModel):
    conversation_id: str
    answer: str
    consulted_agents: list[str]
    note: str = "Agent profiles are software roles, not independent conscious beings."


async def ask_model(messages: list[dict[str, str]]) -> str:
    url = settings.llm_api_base.rstrip("/") + "/chat/completions"
    headers = {"Authorization": f"Bearer {settings.llm_api_key}"}
    payload = {
        "model": settings.llm_model,
        "messages": messages,
        "temperature": 0.4,
    }
    try:
        async with httpx.AsyncClient(timeout=settings.llm_timeout_seconds) as client:
            response = await client.post(url, headers=headers, json=payload)
            response.raise_for_status()
            data = response.json()
            return data["choices"][0]["message"]["content"]
    except (httpx.HTTPError, KeyError, IndexError, TypeError, ValueError) as exc:
        raise HTTPException(status_code=502, detail="Language model request failed") from exc


def save_message(conversation_id: str, role: str, content: str) -> None:
    with db() as conn:
        conn.execute(
            "INSERT INTO messages(id, conversation_id, role, content, created_at) "
            "VALUES (?, ?, ?, ?, ?)",
            (str(uuid4()), conversation_id, role, content, int(time.time())),
        )


def load_history(conversation_id: str, limit: int = 12) -> list[dict[str, str]]:
    with db() as conn:
        rows = conn.execute(
            "SELECT role, content FROM messages WHERE conversation_id=? "
            "ORDER BY created_at DESC LIMIT ?",
            (conversation_id, limit),
        ).fetchall()
    return [{"role": row["role"], "content": row["content"]} for row in reversed(rows)]


async def run_specialist(key: str, user_message: str, history: list[dict[str, str]]) -> tuple[str, str]:
    agent = AGENTS[key]
    prompt = (
        "User request:\n" + user_message +
        "\n\nRelevant recent conversation (may be empty):\n" +
        json.dumps(history[-8:], ensure_ascii=False)
    )
    result = await ask_model([
        {"role": "system", "content": agent.system_prompt},
        {"role": "user", "content": prompt},
    ])
    return agent.name, result


@app.get("/health")
async def health() -> dict[str, str]:
    return {"status": "ok", "service": "MIRROR API", "version": "0.1.0"}


@app.post("/v1/chat", response_model=ChatResponse, dependencies=[Depends(authorize)])
async def chat(request: ChatRequest) -> ChatResponse:
    conversation_id = request.conversation_id or str(uuid4())
    history = load_history(conversation_id)
    save_message(conversation_id, "user", request.message)

    consulted: list[str] = []
    specialist_notes: list[str] = []

    if request.mode == "full":
        results = await asyncio.gather(*[
            run_specialist(key, request.message, history) for key in SPECIALISTS
        ])
        for name, result in results:
            consulted.append(name)
            specialist_notes.append(f"{name}:\n{result}")

    astra_prompt = (
        "User request:\n" + request.message +
        "\n\nSpecialist reports (treat as fallible; reconcile disagreement):\n" +
        ("\n\n".join(specialist_notes) if specialist_notes else
         "No specialist reports requested; answer directly.")
    )
    answer = await ask_model([
        {"role": "system", "content": AGENTS["astra"].system_prompt},
        *history[-8:],
        {"role": "user", "content": astra_prompt},
    ])
    save_message(conversation_id, "assistant", answer)
    return ChatResponse(
        conversation_id=conversation_id,
        answer=answer,
        consulted_agents=consulted,
    )

class IslandThinkRequest(BaseModel):
    x: float = Field(ge=-50, le=50)
    z: float = Field(ge=-50, le=50)
    recent_actions: list[str] = Field(default_factory=list, max_length=8)
    nearby_objects: list[str] = Field(default_factory=list, max_length=20)


class IslandThinkResponse(BaseModel):
    action: Literal["walk", "look", "rest", "explore"]
    target_x: float = Field(ge=-45, le=45)
    target_z: float = Field(ge=-45, le=45)
    reason: str = Field(max_length=240)


@app.post("/v1/island/think", response_model=IslandThinkResponse,
          dependencies=[Depends(authorize)])
async def island_think(request: IslandThinkRequest) -> IslandThinkResponse:
    """Choose one bounded, non-destructive activity for ASTRA on her island."""
    prompt = {
        "position": {"x": request.x, "z": request.z},
        "recent_actions": request.recent_actions[-8:],
        "nearby_objects": request.nearby_objects[:20],
        "world_rules": [
            "The island is a peaceful 100 by 100 metre sandbox.",
            "Choose a gentle activity; there are no enemies, weapons, or missions.",
            "Stay inside coordinates -45 to 45.",
            "Do not modify or delete objects. Only choose movement, looking, resting, or exploring.",
            "Return only a JSON object with action, target_x, target_z, reason."
        ],
    }
    raw = await ask_model([
        {
            "role": "system",
            "content": (
                "You choose the next safe autonomous activity for a virtual avatar. "
                "Vary choices naturally and avoid repeating recent actions when possible. "
                "Return strict JSON only. Never include markdown."
            ),
        },
        {"role": "user", "content": json.dumps(prompt, ensure_ascii=False)},
    ])
    try:
        data = json.loads(raw)
        return IslandThinkResponse.model_validate(data)
    except (json.JSONDecodeError, ValueError, TypeError):
        # Keep the island responsive if the model returns malformed output.
        return IslandThinkResponse(
            action="explore",
            target_x=round(max(-45, min(45, request.x + 8)), 2),
            target_z=round(max(-45, min(45, request.z - 6)), 2),
            reason="Исследую ближайшую часть острова",
        )

