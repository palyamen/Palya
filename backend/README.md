# MIRROR 0.2 API

FastAPI backend for the MIRROR Android client.

## Configuration

Set these environment variables on the server:
- `MIRROR_ACCESS_TOKEN`: long random bearer token used by the Android client.
- `LLM_API_KEY`: provider API key. Server-side only; never put it in the Android app or Git.
- `LLM_MODEL`: model name supported by the configured OpenAI-compatible provider.
- `LLM_API_BASE`: provider API base URL.
- `MIRROR_DB_PATH`: SQLite database path.

The API refuses chat requests until both access token and model credentials are configured. The health endpoint remains public and does not reveal secrets.

## Run

```bash
pip install -r requirements.txt
uvicorn app.main:app --host 0.0.0.0 --port 8000
```

Endpoints:
- `GET /health`
- `GET /agents`
- `POST /v1/chat` with `Authorization: Bearer <MIRROR_ACCESS_TOKEN>`

Chat modes: `quick` (ASTRA direct response) and `full` (five specialist reports synthesized by ASTRA).

Specialist profiles are software roles, not separate conscious entities. Conversation history is stored in SQLite. This first version does not yet expose memory export or deletion controls; do not use it for sensitive information until those controls are implemented and the service is deployed with TLS, authentication, backups, and access restrictions.
