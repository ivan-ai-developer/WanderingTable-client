package ru.gohasoft.wanderingtable.feature.main.screen.createrequest

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.exception.NetworkException
import ru.gohasoft.wanderingtable.core.domain.firstSuccessOrErrorData
import ru.gohasoft.wanderingtable.core.domain.firstSuccessOrErrorResult
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Back
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.ShowSnackbar
import ru.gohasoft.wanderingtable.core.presentation.navigation.router.Router
import ru.gohasoft.wanderingtable.core.presentation.utils.SnackbarScreenConfig
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource.StringResource
import ru.gohasoft.wanderingtable.core.presentation.viewmodel.MviViewModel
import ru.gohasoft.wanderingtable.domain.game.model.catalog.Game
import ru.gohasoft.wanderingtable.domain.game.repository.catalog.GameRepository
import ru.gohasoft.wanderingtable.domain.game.repository.event.GameEventRepository
import ru.gohasoft.wanderingtable.domain.game.repository.table.ClubTableRepository
import ru.gohasoft.wanderingtable.feature.main.R
import ru.gohasoft.wanderingtable.feature.main.mapper.toCreateRequestError
import ru.gohasoft.wanderingtable.feature.main.mapper.toDateFieldLabel
import ru.gohasoft.wanderingtable.feature.main.mapper.toLoadError
import ru.gohasoft.wanderingtable.feature.main.mapper.toTimeFieldLabel
import ru.gohasoft.wanderingtable.feature.main.screen.createrequest.CreateRequestEvent.OnBackClick
import ru.gohasoft.wanderingtable.feature.main.screen.createrequest.CreateRequestEvent.OnDateFieldClick
import ru.gohasoft.wanderingtable.feature.main.screen.createrequest.CreateRequestEvent.OnDatePicked
import ru.gohasoft.wanderingtable.feature.main.screen.createrequest.CreateRequestEvent.OnDatePickerDismissed
import ru.gohasoft.wanderingtable.feature.main.screen.createrequest.CreateRequestEvent.OnGameSelected
import ru.gohasoft.wanderingtable.feature.main.screen.createrequest.CreateRequestEvent.OnNoteChanged
import ru.gohasoft.wanderingtable.feature.main.screen.createrequest.CreateRequestEvent.OnPlayersDecrement
import ru.gohasoft.wanderingtable.feature.main.screen.createrequest.CreateRequestEvent.OnPlayersIncrement
import ru.gohasoft.wanderingtable.feature.main.screen.createrequest.CreateRequestEvent.OnSkillSelected
import ru.gohasoft.wanderingtable.feature.main.screen.createrequest.CreateRequestEvent.OnSubmitClick
import ru.gohasoft.wanderingtable.feature.main.screen.createrequest.CreateRequestEvent.OnTableFieldClick
import ru.gohasoft.wanderingtable.feature.main.screen.createrequest.CreateRequestEvent.OnTablePicked
import ru.gohasoft.wanderingtable.feature.main.screen.createrequest.CreateRequestEvent.OnTablePickerDismissed
import ru.gohasoft.wanderingtable.feature.main.screen.createrequest.CreateRequestEvent.OnTimeFieldClick
import ru.gohasoft.wanderingtable.feature.main.screen.createrequest.CreateRequestEvent.OnTimePicked
import ru.gohasoft.wanderingtable.feature.main.screen.createrequest.CreateRequestEvent.OnTimePickerDismissed
import ru.gohasoft.wanderingtable.feature.main.screen.settings.WatchedGameUi

/**
 * Posts a "find an opponent" request, which the server models as a regular game event.
 *
 * Drafts retain IDs only. Recheck availability on restore and whenever the picker opens.
 */
@HiltViewModel
internal class CreateRequestViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val router: Router,
    private val gameRepository: GameRepository,
    private val gameEventRepository: GameEventRepository,
    private val tableRepository: ClubTableRepository,
) : MviViewModel<CreateRequestState, CreateRequestEvent, Unit>() {

    private var tablesJob: Job? = null
    private var catalogue: List<Game> = emptyList()

    private val _state = MutableStateFlow(restoreDraft())
    override val state: StateFlow<CreateRequestState> = _state.asStateFlow()

    init {
        loadCatalogue()
        if (state.value.tableIds.isNotEmpty()) loadTables()
    }

    override fun onEvent(event: CreateRequestEvent) {
        when (event) {
            OnBackClick -> router.execute(Back())
            is OnGameSelected -> updateDraft { it.copy(selectedGameId = event.gameId, formError = null) }
            OnDateFieldClick -> _state.update { it.copy(isDatePickerVisible = true) }
            OnDatePickerDismissed -> _state.update { it.copy(isDatePickerVisible = false) }
            is OnDatePicked -> applyDate(event.epochMillis)
            OnTimeFieldClick -> _state.update { it.copy(isTimePickerVisible = true) }
            OnTimePickerDismissed -> _state.update { it.copy(isTimePickerVisible = false) }
            is OnTimePicked -> applyTime(event.hour, event.minute)
            OnPlayersIncrement -> updateDraft {
                it.copy(playersNeeded = (it.playersNeeded + 1).coerceAtMost(MAX_PLAYERS_NEEDED))
            }

            OnPlayersDecrement -> updateDraft {
                it.copy(playersNeeded = (it.playersNeeded - 1).coerceAtLeast(1))
            }

            is OnSkillSelected -> updateDraft { it.copy(skillLevel = event.skillLevel) }
            is CreateRequestEvent.CustomDuration -> _state.update { it.copy(customMinutes = event.value) }
            is CreateRequestEvent.DurationSelected -> {
                if (event.minutes < 1 || state.value.isSubmitting) return
                updateDraft { it.copy(durationMinutes = event.minutes, customMinutes = null) }
                onIntervalChanged()
            }
            OnTableFieldClick -> openTables()
            OnTablePickerDismissed -> _state.update { it.copy(isTablePickerVisible = false) }
            CreateRequestEvent.OnClearTables -> updateDraft {
                it.copy(tableIds = emptySet(), formError = null, selectionChanged = false)
            }
            is OnTablePicked -> updateDraft {
                if (it.tablesLoading || it.tableError != null) return@updateDraft it
                if (it.tables.none { table -> table.id == event.id && table.reservations.isEmpty() }) {
                    return@updateDraft it
                }
                val ids = if (event.id in it.tableIds) it.tableIds - event.id else it.tableIds + event.id
                it.copy(tableIds = ids, formError = null, selectionChanged = false)
            }

            is OnNoteChanged -> updateDraft { it.copy(note = event.note) }
            OnSubmitClick -> submit()
        }
    }

    private fun openTables(conflict: Boolean = false) {
        if (state.value.isSubmitting) return
        _state.update { it.copy(isTablePickerVisible = true, selectionChanged = it.selectionChanged || conflict) }
        loadTables()
    }

    private fun onIntervalChanged() {
        tablesJob?.cancel()
        _state.update { it.copy(tables = emptyList(), tablesLoading = false, tableError = null) }
        if (state.value.tableIds.isNotEmpty()) loadTables()
    }

    private fun loadTables() {
        val request = state.value
        if (request.tablesLoading) return
        _state.update { it.copy(tablesLoading = true, tableError = null) }
        tablesJob?.cancel()
        tablesJob = viewModelScope.launch {
            tableRepository.getTables(
                freeOnly = false,
                start = request.start,
                end = request.end,
                forceRefresh = true,
            ).collect { result ->
                if (request.start != state.value.start || request.end != state.value.end) return@collect
                if (result !is Result.Success || result.data == null) {
                    _state.update {
                        it.copy(
                            tables = result.data ?: it.tables,
                            tablesLoading = result is Result.Loading,
                            tableError = when (result) {
                                is Result.Loading -> null
                                is Result.Error -> result.error.toLoadError()
                                else -> StringResource(R.string.tables_load_failed)
                            },
                        )
                    }
                    return@collect
                }
                val tables = result.data.orEmpty()
                val available = tables.filter { it.reservations.isEmpty() }.map { it.id }.toSet()
                updateDraft { current ->
                    val ids = current.tableIds.intersect(available)
                    current.copy(
                        tables = tables,
                        tableIds = ids,
                        tablesLoading = false,
                        selectionChanged = current.selectionChanged || ids != current.tableIds,
                    )
                }
            }
        }
    }

    private fun loadCatalogue() {
        viewModelScope.launch {
            catalogue = gameRepository.getGames().firstSuccessOrErrorData().orEmpty()
            _state.update { current ->
                current.copy(
                    isLoading = false,
                    games = catalogue.map { WatchedGameUi(id = it.id, name = it.name) },
                )
            }
        }
    }

    private fun applyDate(epochMillis: Long) {
        val picked = Instant.ofEpochMilli(epochMillis).atZone(UTC).toLocalDate()
        val current = Instant.ofEpochMilli(_state.value.startsAtEpochMillis).atZone(zone)
        applyStartsAt(picked.atTime(current.toLocalTime()).atZone(zone).toInstant())
        _state.update { it.copy(isDatePickerVisible = false) }
    }

    private fun applyTime(hour: Int, minute: Int) {
        val current = Instant.ofEpochMilli(_state.value.startsAtEpochMillis).atZone(zone)
        val updated = current.toLocalDate().atTime(LocalTime.of(hour, minute)).atZone(zone)
        applyStartsAt(updated.toInstant())
        _state.update { it.copy(isTimePickerVisible = false) }
    }

    private fun applyStartsAt(instant: Instant) {
        updateDraft { current ->
            current.copy(
                startsAtEpochMillis = instant.toEpochMilli(),
                dateLabel = instant.toDateFieldLabel(zone),
                timeLabel = instant.toTimeFieldLabel(zone),
            )
        }
        onIntervalChanged()
    }

    private fun submit() {
        val current = state.value
        val gameId = current.selectedGameId ?: run {
            _state.update { it.copy(formError = StringResource(R.string.create_request_error_no_game)) }
            return
        }
        if (current.isSubmitting || (current.tablesLoading && current.tableIds.isNotEmpty())) return

        val game = catalogue.firstOrNull { it.id == gameId }
        // Checked here as well as server-side, so an impossible seat count is caught before the
        // round trip rather than coming back as an opaque 400.
        if (game != null && !game.allows(current.playersNeeded)) {
            _state.update {
                it.copy(
                    formError = StringResource(
                        R.string.create_request_error_player_bounds,
                        listOf(
                            game.minPlayers?.toString().orEmpty(),
                            game.maxPlayers?.toString().orEmpty(),
                        ),
                    )
                )
            }
            return
        }

        _state.update { it.copy(isSubmitting = true, formError = null) }
        viewModelScope.launch {
            val result = gameEventRepository.createRegularGame(
                gameId = gameId,
                title = game?.name ?: current.games.firstOrNull { it.id == gameId }?.name.orEmpty(),
                description = current.note.takeIf(String::isNotBlank),
                startsAt = Instant.ofEpochMilli(current.startsAtEpochMillis),
                durationMinutes = current.durationMinutes,
                minParticipants = game?.minPlayers ?: current.playersNeeded,
                maxParticipants = current.playersNeeded,
                tableIds = current.tableIds.toList(),
            ).firstSuccessOrErrorResult()

            _state.update { it.copy(isSubmitting = false) }
            if (result is Result.Error) {
                if (result.error is NetworkException.Conflict && current.tableIds.isNotEmpty()) {
                    openTables(conflict = true)
                } else {
                    _state.update { it.copy(formError = result.error.toCreateRequestError()) }
                }
                return@launch
            }
            clearDraft()
            router.execute(
                ShowSnackbar(
                    SnackbarScreenConfig { message(StringResource(R.string.create_request_posted)) }
                ),
                Back(),
            )
        }
    }

    private fun Game.allows(currentPlayers: Int): Boolean {
        val lowerBound = minPlayers ?: return true
        val upperBound = maxPlayers ?: return true
        return currentPlayers in lowerBound..upperBound
    }

    private fun updateDraft(transform: (CreateRequestState) -> CreateRequestState) {
        _state.update { current ->
            val updated = transform(current)
            saveDraft(updated)
            updated
        }
    }

    private fun saveDraft(state: CreateRequestState) {
        savedStateHandle[KEY_GAME_ID] = state.selectedGameId
        savedStateHandle[KEY_STARTS_AT] = state.startsAtEpochMillis
        savedStateHandle[KEY_DURATION] = state.durationMinutes
        savedStateHandle[KEY_PLAYERS] = state.playersNeeded
        savedStateHandle[KEY_SKILL] = state.skillLevel.name
        savedStateHandle[KEY_TABLE] = ArrayList(state.tableIds)
        savedStateHandle[KEY_NOTE] = state.note
    }

    private fun clearDraft() {
        tablesJob?.cancel()
        listOf(KEY_GAME_ID, KEY_STARTS_AT, KEY_DURATION, KEY_PLAYERS, KEY_SKILL, KEY_TABLE, KEY_NOTE)
            .forEach { key -> savedStateHandle.remove<Any>(key) }
    }

    private fun restoreDraft(): CreateRequestState {
        val startsAt = savedStateHandle.get<Long>(KEY_STARTS_AT)?.takeIf { it > 0L }
            ?: defaultStartsAt().toEpochMilli()
        val instant = Instant.ofEpochMilli(startsAt)
        return CreateRequestState(
            selectedGameId = savedStateHandle[KEY_GAME_ID],
            startsAtEpochMillis = startsAt,
            dateLabel = instant.toDateFieldLabel(zone),
            timeLabel = instant.toTimeFieldLabel(zone),
            durationMinutes = savedStateHandle[KEY_DURATION] ?: 90,
            playersNeeded = savedStateHandle[KEY_PLAYERS] ?: 1,
            skillLevel = savedStateHandle.get<String>(KEY_SKILL)
                ?.let { name -> SkillLevelUi.entries.firstOrNull { it.name == name } }
                ?: SkillLevelUi.ANY,
            tableIds = savedStateHandle.get<ArrayList<String>>(KEY_TABLE).orEmpty().toSet(),
            note = savedStateHandle[KEY_NOTE] ?: "",
        )
    }

    /** Tomorrow evening: the club's usual slot, and always a valid future start. */
    private fun defaultStartsAt(): Instant = LocalDate.now(zone)
        .plusDays(1)
        .atTime(DEFAULT_HOUR, 0)
        .atZone(zone)
        .toInstant()

    private val zone: ZoneId get() = ZoneId.systemDefault()

    private companion object {
        /** The Material date picker reports the selected day as UTC midnight. */
        val UTC: ZoneId = ZoneId.of("UTC")

        const val MIN_PARTICIPANTS = 2
        const val MAX_PLAYERS_NEEDED = 11
        const val DEFAULT_HOUR = 19

        const val KEY_DURATION = "draft_duration_minutes"

        const val KEY_GAME_ID = "draft_game_id"
        const val KEY_STARTS_AT = "draft_starts_at"
        const val KEY_PLAYERS = "draft_players"
        const val KEY_SKILL = "draft_skill"
        const val KEY_TABLE = "draft_table_ids"
        const val KEY_NOTE = "draft_note"
    }
}
