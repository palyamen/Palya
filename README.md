# MIRROR

MIRROR is planned as a multi-agent assistant with ASTRA as coordinator and five specialist roles.

## Current prototype

- Android application shell (Kotlin).
- Agent role registry and deterministic permission policy.
- Initial memory and audit-event data models.
- GitHub Actions workflow intended to build a debug APK.

**Important:** this is a foundation, not a connected autonomous AI. No model API, server, database, semantic memory, speech interface, or real multi-agent orchestration is connected yet.

## Agent council

- ASTRA — coordinator and final synthesis.
- LOGIC — analysis and calculations.
- SKEPTIC — challenge assumptions and identify risks.
- CREATOR — generate alternatives.
- ARCHIVIST — manage approved memory.
- STRATEGIST — plan steps and consequences.

## Autonomy and approval

The initial policy is deliberately conservative:
- Internal reasoning and reading approved memory can be allowed at the highest autonomy level.
- Writing memory requires approval in the first version.
- Sending messages, spending money, changing accounts, and deleting user data always require explicit user approval.
- The app must eventually expose a pause/stop control and an audit log.

## Planned architecture

1. Android client: Kotlin.
2. API: Python + FastAPI.
3. Database: PostgreSQL; pgvector for semantic retrieval when needed.
4. Model gateway: provider API called only by the server.
5. Background tasks: bounded queue with cancellation and per-task permissions.

## Security requirements

- Never commit API keys, passwords, or personal tokens.
- Store secrets in GitHub Actions secrets or server-side secret storage.
- Use HTTPS and authenticated API requests.
- Keep memory export, correction, and deletion under user control.
- Require explicit confirmation for external or irreversible actions.

## Next implementation milestones

1. Complete and verify Android build.
2. Add usable dashboard and agent status screens.
3. Add local settings and a stop/pause control.
4. Implement backend health endpoint and authenticated Android connection.
5. Add database-backed memory and audit log.
6. Connect model gateway and orchestrate agent opinions.
