package ru.gohasoft.wanderingtable.domain.game.model.event

sealed interface PlayerResult {
    val userId: String

    data class Points(override val userId: String, val score: Int) : PlayerResult
    data class Placement(override val userId: String, val place: Int) : PlayerResult
    data class Outcome(override val userId: String, val outcome: PlayerOutcome) : PlayerResult
}
