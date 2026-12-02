# MIRROR 1.0

MIRROR is an advanced, multi-agent AI assistant with ASTRA as the coordinating intelligence.

## Architecture
- **ASTRA** — coordinator; delegates work, evaluates agent outputs, and produces the final response.
- **LOGIC** — checks reasoning, assumptions, and factual consistency.
- **SKEPTIC** — searches for counterarguments, risks, and failure modes.
- **CREATOR** — generates alternatives and novel approaches.
- **ARCHIVIST** — retrieves relevant conversation history and project context.
- **STRATEGIST** — evaluates consequences and proposes plans.

The agents are distinct prompt-and-task profiles. They are not separate conscious beings. They can use the same configured language model, and their outputs are explicitly treated as suggestions to be checked by ASTRA.

## First milestone
This branch starts the backend foundation:
- FastAPI service
- SQLite conversation/event persistence for development
- OpenAI-compatible Chat Completions provider adapter
- Agent profile registry and ASTRA orchestration
- Token-protected API

## Run locally
1. Copy `.env.example` to `.env` and set `MIRROR_ACCESS_TOKEN`, `LLM_API_KEY`, and `LLM_MODEL`.
2. Install: `pip install -r backend/requirements.txt`
3. Run from `MIRROR/backend`: `uvicorn app.main:app --host 0.0.0.0 --port 8000`

Never commit real API keys. The island client connects from its **MIRROR API** panel using the deployed HTTPS base URL and `MIRROR_ACCESS_TOKEN`; keep `LLM_API_KEY` only on the server. The `/v1/island/think` endpoint returns a bounded target and a short reason; the client can fall back to local wandering if the server is unavailable. For production, add rate limits, encrypted secrets, backups, and user-controlled memory management.
