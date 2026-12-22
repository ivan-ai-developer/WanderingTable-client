package ru.gohasoft.wanderingtable.feature.main.screen.createrequest

import java.time.Instant
import ru.gohasoft.wanderingtable.core.domain.model.event.ClubTable
import java.time.LocalTime
import java.time.ZoneId
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource
import ru.gohasoft.wanderingtable.feature.main.screen.settings.WatchedGameUi

/**
 * The "Find an Opponent" form.
 *
 * [skillLevel] remains local. [tableIds] contains the optional reservations.
 */
internal data class CreateRequestState(
    val isLoading: Boolean = true,
    val games: List<WatchedGameUi> = emptyList(),
    val selectedGameId: String? = null,
    /** Wall-clock start, held as epoch millis so it survives process death in one key. */
    val startsAtEpochMillis: Long = 0L,
    val dateLabel: String = "",
    val timeLabel: String = "",
    val durationMinutes: Int = 90,
    val customMinutes: String? = null,
    val playersNeeded: Int = 1,
    val skillLevel: SkillLevelUi = SkillLevelUi.ANY,
    val tableIds: Set<String> = emptySet(),
    val tables: List<ClubTable> = emptyList(),
    val tablesLoading: Boolean = false,
    val tableError: TextResource? = null,
    val selectionChanged: Boolean = false,
    val note: String = "",
    val isDatePickerVisible: Boolean = false,
    val isTimePickerVisible: Boolean = false,
    val isTablePickerVisible: Boolean = false,
    val isSubmitting: Boolean = false,
    val formError: TextResource? = null,
) {
    val start: Instant get() = Instant.ofEpochMilli(startsAtEpochMillis)
    val end: Instant get() = start.plusSeconds(durationMinutes * 60L)

    val startTime: LocalTime
        get() = Instant.ofEpochMilli(startsAtEpochMillis).atZone(ZoneId.systemDefault()).toLocalTime()

    val selectedTables: List<ClubTable> get() = tables.filter { it.id in tableIds && it.reservations.isEmpty() }
}
