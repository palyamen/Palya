from enum import Enum
from fastapi import FastAPI
from pydantic import BaseModel

app = FastAPI(title="MIRROR API", version="0.1.0")


class Agent(BaseModel):
    id: str
    title: str
    responsibility: str


AGENTS = [
    Agent(id="ASTRA", title="Главный интеллект", responsibility="Координация и итоговый ответ."),
    Agent(id="LOGIC", title="Аналитик", responsibility="Факты, логика и расчёты."),
    Agent(id="SKEPTIC", title="Критик", responsibility="Проверка ошибок и рисков."),
    Agent(id="CREATOR", title="Изобретатель", responsibility="Новые идеи и альтернативы."),
    Agent(id="ARCHIVIST", title="Хранитель памяти", responsibility="Управление разрешённой памятью."),
    Agent(id="STRATEGIST", title="Стратег", responsibility="Планирование и оценка последствий."),
]


class Autonomy(str, Enum):
    suggest_only = "SUGGEST_ONLY"
    prepare_for_approval = "PREPARE_FOR_APPROVAL"
    execute_safe_internal = "EXECUTE_SAFE_INTERNAL"


class Action(str, Enum):
    think = "THINK"
    search = "SEARCH"
    read_memory = "READ_MEMORY"
    write_memory = "WRITE_MEMORY"
    send_message = "SEND_MESSAGE"
    spend_money = "SPEND_MONEY"
    change_account = "CHANGE_ACCOUNT"
    delete_user_data = "DELETE_USER_DATA"


class PolicyRequest(BaseModel):
    action: Action
    autonomy: Autonomy


class PolicyResponse(BaseModel):
    decision: str
    explanation: str


@app.get("/health")
def health():
    return {"service": "MIRROR API", "status": "ok", "ai_connected": False}


@app.get("/agents", response_model=list[Agent])
def agents():
    return AGENTS


@app.post("/policy/check", response_model=PolicyResponse)
def check_policy(request: PolicyRequest):
    external_or_destructive = {
        Action.send_message,
        Action.spend_money,
        Action.change_account,
        Action.delete_user_data,
    }
    if request.action in external_or_destructive:
        return PolicyResponse(
            decision="REQUIRE_USER_APPROVAL",
            explanation="Внешние, финансовые и необратимые действия требуют явного подтверждения пользователя.",
        )

    if request.autonomy != Autonomy.execute_safe_internal:
        return PolicyResponse(
            decision="REQUIRE_USER_APPROVAL",
            explanation="Выбранный уровень самостоятельности не разрешает автоматическое выполнение.",
        )

    if request.action in {Action.think, Action.search, Action.read_memory}:
        return PolicyResponse(
            decision="ALLOW",
            explanation="Это безопасное внутреннее действие в рамках выбранного уровня.",
        )

    return PolicyResponse(
        decision="REQUIRE_USER_APPROVAL",
        explanation="Запись памяти пока требует подтверждения пользователя.",
    )
