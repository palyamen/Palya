# MIRROR API — first backend skeleton

Run locally:

```bash
cd backend
python -m venv .venv
# activate the virtual environment
pip install -r requirements.txt
uvicorn app.main:app --reload
```

Endpoints:
- `GET /health` — service status. It deliberately reports `ai_connected: false`.
- `GET /agents` — current six agent profiles.
- `POST /policy/check` — deterministic permission decision.

This is not yet connected to an AI model or database. Before public deployment, add authentication, HTTPS, rate limits, structured audit logging, persistent user-controlled memory, and secret management. Never place model API keys in the Android app or commit them to Git.
