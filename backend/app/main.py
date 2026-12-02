"""MIRROR API: ASTRA coordinator and five specialist modules."""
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
from fastapi import Depends, FastAPI, Header, HTTPException
from pydantic import BaseModel, Field
from pydantic_settings import BaseSettings, SettingsConfigDict

from .agents import AGENTS, SPECIALISTS


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", extra="ignore")
    mirror_access_token: str = ""
    llm_api_base: str = "https://api.openai.com/v1"
    llm_api_key: str = ""
    llm_model: str = ""
    llm_timeout_seconds: float = 60
    mirror_db_path: str = "./mirror.db"


settings = Settings()
app = FastAPI(title="MIRROR API", version="0.2.0")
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
    if not settings.mirror_access_token:
        raise HTTPException(status_code=503, detail="MIRROR access token is not configured")
    expected = f"Bearer {settings.mirror_access_token}"
    if not authorization or not secrets.compare_digest(authorization, expected):
        raise HTTPException(status_code=401, detail="Unauthorized")


class AgentResponse(BaseModel):
    id: str
    title: str
    responsibility: str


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
    if not settings.llm_api_key or not settings.llm_model:
        raise HTTPException(status_code=503, detail="Language model is not configured on the server")
    url = settings.llm_api_base.rstrip("/") + "/chat/completions"
    headers = {"Authorization": f"Bearer {settings.llm_api_key}"}
    payload = {"model": settings.llm_model, "messages": messages, "temperature": 0.4}
    try:
        async with httpx.AsyncClient(timeout=settings.llm_timeout_seconds) as client:
            response = await client.post(url, headers=headers, json=payload)
            response.raise_for_status()
            data = response.json()
            content = data["choices"][0]["message"]["content"]
            if not isinstance(content, str) or not content.strip():
                raise ValueError("Empty model response")
            return content
    except (httpx.HTTPError, KeyError, IndexError, TypeError, ValueError) as exc:
        raise HTTPException(status_code=502, detail="Language model request failed") from exc


def save_message(conversation_id: str, role: str, content: str) -> None:
    with db() as conn:
        conn.execute(
            "INSERT INTO messages(id, conversation_id, role, content, created_at) VALUES (?, ?, ?, ?, ?)",
            (str(uuid4()), conversation_id, role, content, int(time.time())),
        )


def load_history(conversation_id: str, limit: int = 12) -> list[dict[str, str]]:
    with db() as conn:
        rows = conn.execute(
            "SELECT role, content FROM messages WHERE conversation_id=? ORDER BY created_at DESC LIMIT ?",
            (conversation_id, limit),
        ).fetchall()
    return [{"role": row["role"], "content": row["content"]} for row in reversed(rows)]


async def run_specialist(key: str, user_message: str, history: list[dict[str, str]]) -> tuple[str, str]:
    agent = AGENTS[key]
    prompt = (
        "User request:\n" + user_message
        + "\n\nRelevant recent conversation (may be empty):\n"
        + json.dumps(history[-8:], ensure_ascii=False)
    )
    result = await ask_model([
        {"role": "system", "content": agent.system_prompt},
        {"role": "user", "content": prompt},
    ])
    return agent.name, result


@app.get("/health")
async def health() -> dict[str, object]:
    configured = bool(settings.mirror_access_token and settings.llm_api_key and settings.llm_model)
    return {
        "status": "ok",
        "service": "MIRROR API",
        "version": "0.2.0",
        "ai_configured": configured,
    }


@app.get("/agents", response_model=list[AgentResponse])
async def agents() -> list[AgentResponse]:
    return [
        AgentResponse(id=agent.name, title=agent.purpose, responsibility=agent.purpose)
        for agent in AGENTS.values()
    ]


@app.post("/v1/chat", response_model=ChatResponse, dependencies=[Depends(authorize)])
async def chat(request: ChatRequest) -> ChatResponse:
    conversation_id = request.conversation_id or str(uuid4())
    history = load_history(conversation_id)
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
        "User request:\n" + request.message
        + "\n\nSpecialist reports (treat as fallible; reconcile disagreement):\n"
        + ("\n\n".join(specialist_notes) if specialist_notes else "No specialist reports requested; answer directly.")
    )
    answer = await ask_model([
        {"role": "system", "content": AGENTS["astra"].system_prompt},
        *history[-8:],
        {"role": "user", "content": astra_prompt},
    ])
    save_message(conversation_id, "user", request.message)
    save_message(conversation_id, "assistant", answer)
    return ChatResponse(conversation_id=conversation_id, answer=answer, consulted_agents=consulted)
