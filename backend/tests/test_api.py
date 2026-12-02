from fastapi.testclient import TestClient

from app.main import app, settings

client = TestClient(app)


def test_health_endpoint_is_public_and_does_not_claim_ai_when_unconfigured():
    old = (settings.mirror_access_token, settings.llm_api_key, settings.llm_model)
    settings.mirror_access_token = ""
    settings.llm_api_key = ""
    settings.llm_model = ""
    try:
        response = client.get("/health")
        assert response.status_code == 200
        assert response.json()["service"] == "MIRROR API"
        assert response.json()["ai_configured"] is False
    finally:
        settings.mirror_access_token, settings.llm_api_key, settings.llm_model = old


def test_agent_registry_has_six_roles():
    response = client.get("/agents")
    assert response.status_code == 200
    assert [agent["id"] for agent in response.json()] == [
        "ASTRA", "LOGIC", "SKEPTIC", "CREATOR", "ARCHIVIST", "STRATEGIST"
    ]


def test_chat_requires_authentication():
    old = settings.mirror_access_token
    settings.mirror_access_token = "test-secret"
    try:
        response = client.post("/v1/chat", json={"message": "hello"})
        assert response.status_code == 401
    finally:
        settings.mirror_access_token = old


def test_chat_fails_closed_when_server_secret_is_not_configured():
    old = settings.mirror_access_token
    settings.mirror_access_token = ""
    try:
        response = client.post(
            "/v1/chat",
            headers={"Authorization": "Bearer anything"},
            json={"message": "hello"},
        )
        assert response.status_code == 503
    finally:
        settings.mirror_access_token = old
