package com.mirror.ai.core

/**
 * MIRROR's first deterministic domain layer.
 * This file defines roles and safety rules; it does not call an AI model.
 */
enum class AgentId {
    ASTRA, LOGIC, SKEPTIC, CREATOR, ARCHIVIST, STRATEGIST
}

data class AgentProfile(
    val id: AgentId,
    val title: String,
    val responsibility: String
)

object AgentRegistry {
    val all = listOf(
        AgentProfile(AgentId.ASTRA, "Главный интеллект", "Координация, итоговый ответ и контроль правил."),
        AgentProfile(AgentId.LOGIC, "Аналитик", "Факты, причинно-следственные связи и расчёты."),
        AgentProfile(AgentId.SKEPTIC, "Критик", "Поиск ошибок, рисков и слабых мест плана."),
        AgentProfile(AgentId.CREATOR, "Изобретатель", "Новые идеи и альтернативные решения."),
        AgentProfile(AgentId.ARCHIVIST, "Хранитель памяти", "Структурирование и поиск разрешённых воспоминаний."),
        AgentProfile(AgentId.STRATEGIST, "Стратег", "Планирование шагов и оценка последствий.")
    )
}

enum class AutonomyLevel {
    SUGGEST_ONLY,
    PREPARE_FOR_APPROVAL,
    EXECUTE_SAFE_INTERNAL
}

enum class ActionType {
    THINK, SEARCH, READ_MEMORY, WRITE_MEMORY,
    SEND_MESSAGE, SPEND_MONEY, CHANGE_ACCOUNT, DELETE_USER_DATA
}

enum class PermissionDecision {
    ALLOW, REQUIRE_USER_APPROVAL, DENY
}

object SafetyPolicy {
    fun decide(action: ActionType, level: AutonomyLevel): PermissionDecision {
        // External, financial, account and destructive actions are never autonomous.
        if (action in setOf(
                ActionType.SEND_MESSAGE,
                ActionType.SPEND_MONEY,
                ActionType.CHANGE_ACCOUNT,
                ActionType.DELETE_USER_DATA
            )
        ) return PermissionDecision.REQUIRE_USER_APPROVAL

        return when (level) {
            AutonomyLevel.SUGGEST_ONLY -> PermissionDecision.REQUIRE_USER_APPROVAL
            AutonomyLevel.PREPARE_FOR_APPROVAL -> PermissionDecision.REQUIRE_USER_APPROVAL
            AutonomyLevel.EXECUTE_SAFE_INTERNAL -> when (action) {
                ActionType.THINK, ActionType.SEARCH, ActionType.READ_MEMORY -> PermissionDecision.ALLOW
                ActionType.WRITE_MEMORY -> PermissionDecision.REQUIRE_USER_APPROVAL
                else -> PermissionDecision.DENY
            }
        }
    }
}

data class MemoryEntry(
    val id: String,
    val title: String,
    val content: String,
    val createdAtEpochMs: Long,
    val isUserApproved: Boolean,
    val tags: List<String> = emptyList()
)

enum class EventStatus { PLANNED, APPROVAL_REQUIRED, COMPLETED, REJECTED, FAILED }

data class AuditEvent(
    val id: String,
    val agent: AgentId,
    val action: ActionType,
    val reason: String,
    val status: EventStatus,
    val createdAtEpochMs: Long
)
