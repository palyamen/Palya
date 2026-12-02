from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)


def test_health_reports_model_not_connected_yet():
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json() == {
        "service": "MIRROR API",
        "status": "ok",
        "ai_connected": False,
    }


def test_agent_registry_has_all_six_roles():
    response = client.get("/agents")
    assert response.status_code == 200
    agents = response.json()
    assert [agent["id"] for agent in agents] == [
        "ASTRA", "LOGIC", "SKEPTIC", "CREATOR", "ARCHIVIST", "STRATEGIST"
    ]


def test_safe_internal_action_can_be_allowed_at_highest_level():
    response = client.post(
        "/policy/check",
        json={"action": "READ_MEMORY", "autonomy": "EXECUTE_SAFE_INTERNAL"},
    )
    assert response.status_code == 200
    assert response.json()["decision"] == "ALLOW"


def test_memory_writes_still_need_approval():
    response = client.post(
        "/policy/check",
        json={"action": "WRITE_MEMORY", "autonomy": "EXECUTE_SAFE_INTERNAL"},
    )
    assert response.status_code == 200
    assert response.json()["decision"] == "REQUIRE_USER_APPROVAL"


def test_external_and_destructive_actions_always_need_approval():
    protected_actions = [
        "SEND_MESSAGE", "SPEND_MONEY", "CHANGE_ACCOUNT", "DELETE_USER_DATA"
    ]
    for action in protected_actions:
        response = client.post(
            "/policy/check",
            json={"action": action, "autonomy": "EXECUTE_SAFE_INTERNAL"},
        )
        assert response.status_code == 200
        assert response.json()["decision"] == "REQUIRE_USER_APPROVAL"


def test_unknown_action_is_rejected():
    response = client.post(
        "/policy/check",
        json={"action": "DO_ANYTHING", "autonomy": "EXECUTE_SAFE_INTERNAL"},
    )
    assert response.status_code == 422
