package ru.gohasoft.wanderingtable.feature.main.screen.gamedetail

import androidx.compose.runtime.Stable
import ru.gohasoft.wanderingtable.core.domain.model.event.GameEventStatus
import ru.gohasoft.wanderingtable.core.domain.model.event.PlayerOutcome
import ru.gohasoft.wanderingtable.core.domain.model.event.PlayerResult
import ru.gohasoft.wanderingtable.core.domain.model.game.GameResultType
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource

internal data class PlayerUi(
    val name: TextResource,
    val initials: String,
    val level: TextResource?,
    val winRateLabel: TextResource?,
    val id: String,
)

@Stable
internal data class GameDetailState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val title: String = "",
    val eventTypeLabel: TextResource? = null,
    val isCompetition: Boolean = false,
    val hostLine: TextResource? = null,
    val hostId: String = "",
    val hostInitials: String = "?",
    val avatars: Map<String, ByteArray> = emptyMap(),
    val skillLabel: TextResource? = null,
    val dateTimeLabel: String? = null,
    val tableNames: List<String> = emptyList(),
    val tableNumber: Int? = null,
    val playersLabel: TextResource? = null,
    val players: List<PlayerUi> = emptyList(),
    val note: String? = null,
    val status: GameEventStatus? = null,
    val canManage: Boolean = false,
    val missingPlayers: Int = 0,
    val resultType: GameResultType? = null,
    val submitError: TextResource? = null,
    val editingResults: Boolean = false,
    val entries: Map<String, String> = emptyMap(),
    val action: GameDetailAction = GameDetailAction.NONE,
    val isActionInProgress: Boolean = false,
    val error: TextResource? = null,
) {
    val isBusy: Boolean get() = isLoading || isRefreshing || isActionInProgress
    val showStart: Boolean get() = canManage && status == GameEventStatus.PLANNED
    val canStart: Boolean get() = showStart && missingPlayers == 0 && !isBusy
    val showFinish: Boolean get() = canManage && status == GameEventStatus.IN_PROGRESS

    fun results(): List<PlayerResult>? {
        if (players.isEmpty()) return null
        return players.map { player ->
            val id = player.id
            val value = entries[id] ?: return null
            when (resultType) {
                GameResultType.POINTS -> PlayerResult.Points(id, value.toIntOrNull() ?: return null)
                GameResultType.PLACEMENT -> PlayerResult.Placement(
                    id, value.toIntOrNull()?.takeIf { it > 0 } ?: return null,
                )
                GameResultType.WIN_LOSS -> PlayerResult.Outcome(
                    id, PlayerOutcome.entries.find { it.name == value } ?: return null,
                )
                null -> return null
            }
        }
    }

    val isLoaded: Boolean get() = !isLoading && title.isNotEmpty()
}
