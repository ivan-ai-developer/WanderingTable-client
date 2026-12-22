package ru.gohasoft.wanderingtable.core.domain.model.event

enum class PlayerOutcome { WIN, LOSS, DRAW }

sealed interface PlayerResult {
    val userId: String

    data class Points(override val userId: String, val score: Int) : PlayerResult
    data class Placement(override val userId: String, val place: Int) : PlayerResult
    data class Outcome(override val userId: String, val outcome: PlayerOutcome) : PlayerResult
}
