package ru.gohasoft.wanderingtable.feature.main.screen.gamedetail

import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.exception.NetworkException
import ru.gohasoft.wanderingtable.core.domain.firstSuccessOrErrorData
import ru.gohasoft.wanderingtable.core.domain.firstSuccessOrErrorResult
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Back
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.ShowSnackbar
import ru.gohasoft.wanderingtable.core.presentation.navigation.router.Router
import ru.gohasoft.wanderingtable.core.presentation.utils.SnackbarScreenConfig
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource.StringResource
import ru.gohasoft.wanderingtable.core.presentation.viewmodel.MviViewModel
import ru.gohasoft.wanderingtable.domain.auth.repository.AuthRepository
import ru.gohasoft.wanderingtable.domain.game.model.catalog.Game
import ru.gohasoft.wanderingtable.domain.game.model.event.GameEvent
import ru.gohasoft.wanderingtable.domain.game.model.event.GameEventStatus
import ru.gohasoft.wanderingtable.domain.game.model.event.GameEventType
import ru.gohasoft.wanderingtable.domain.game.repository.catalog.GameRepository
import ru.gohasoft.wanderingtable.domain.game.repository.event.GameEventRepository
import ru.gohasoft.wanderingtable.domain.user.model.Role
import ru.gohasoft.wanderingtable.feature.main.R
import ru.gohasoft.wanderingtable.feature.main.deeplink.EventLinkDetails
import ru.gohasoft.wanderingtable.feature.main.mapper.toCancelError
import ru.gohasoft.wanderingtable.feature.main.mapper.toDateTimeLabel
import ru.gohasoft.wanderingtable.feature.main.mapper.toInitials
import ru.gohasoft.wanderingtable.feature.main.mapper.toJoinError
import ru.gohasoft.wanderingtable.feature.main.mapper.toLeaveError
import ru.gohasoft.wanderingtable.feature.main.mapper.toLoadError
import ru.gohasoft.wanderingtable.feature.main.mapper.winsToLevelLabel
import ru.gohasoft.wanderingtable.feature.main.screen.gamedetail.GameDetailEvent.OnBackClick
import ru.gohasoft.wanderingtable.feature.main.screen.gamedetail.GameDetailEvent.OnPrimaryActionClick
import ru.gohasoft.wanderingtable.feature.main.screen.gamedetail.GameDetailEvent.OnRetryClick

/**
 * One play in full. Unlike the list, `GET /events/{id}` fills in `participants`, which is what
 * lets this screen tell a member from a stranger and pick the right call to action.
 */
@HiltViewModel(assistedFactory = GameDetailViewModel.Factory::class)
internal class GameDetailViewModel @AssistedInject constructor(
    @Assisted private val screen: GameDetailScreen,
    private val router: Router,
    private val authRepository: AuthRepository,
    private val gameRepository: GameRepository,
    private val gameEventRepository: GameEventRepository,
    private val linkDetails: EventLinkDetails,
) : MviViewModel<GameDetailState, GameDetailEvent, Unit>() {

    @AssistedFactory
    interface Factory {
        fun create(screen: GameDetailScreen): GameDetailViewModel
    }

    private val _state = MutableStateFlow(GameDetailState())
    override val state: StateFlow<GameDetailState> = _state.asStateFlow()

    private var hasResumed = false
    private var loadJob: Job? = null

    init {
        load(prefetched = linkDetails.take(screen.eventId))
        viewModelScope.launch {
            linkDetails.updates.collect {
                val event = linkDetails.take(screen.eventId) ?: return@collect
                if (!state.value.editingResults && !state.value.isActionInProgress) {
                    load(refreshing = state.value.isLoaded, prefetched = event)
                }
            }
        }
    }

    override fun onEvent(event: GameDetailEvent) {
        when (event) {
            GameDetailEvent.OnResume -> {
                if (hasResumed) refresh()
                hasResumed = true
            }
            GameDetailEvent.OnRefresh -> refresh()
            GameDetailEvent.OnStartClick -> changeStatus(start = true)
            GameDetailEvent.OnFinishClick -> _state.update {
                if (it.showFinish && !it.isBusy) it.copy(editingResults = true) else it
            }
            GameDetailEvent.OnDismissResults -> _state.update {
                if (it.isActionInProgress) it else it.copy(editingResults = false)
            }
            is GameDetailEvent.OnResultChanged -> _state.update {
                if (it.editingResults && !it.isActionInProgress) {
                    it.copy(submitError = null, entries = it.entries + (event.id to event.value))
                } else it
            }
            GameDetailEvent.OnSubmitResults -> changeStatus(start = false)
            OnBackClick -> router.execute(Back())
            OnPrimaryActionClick -> runPrimaryAction()
            OnRetryClick -> if (!state.value.isBusy) load()
        }
    }

    private fun refresh() {
        val current = state.value
        if (!current.isBusy && !current.editingResults) load(refreshing = current.isLoaded)
    }

    private fun load(refreshing: Boolean = false, prefetched: GameEvent? = null) {
        loadJob?.cancel()
        _state.update {
            if (refreshing) it.copy(isRefreshing = true)
            else GameDetailState()
        }
        loadJob = viewModelScope.launch {
            val user = authRepository.getSession().firstSuccessOrErrorData()?.user
            val result = prefetched?.let { Result.Success(it) }
                ?: gameEventRepository.getEvent(screen.eventId).firstSuccessOrErrorResult()
            val event = result?.data
            if (result is Result.Error || event == null) {
                val cause = (result as? Result.Error)?.error
                val error = cause?.toLoadError() ?: StringResource(R.string.main_error_not_found)
                if (refreshing && cause != null && cause !is NetworkException.NotFound) {
                    _state.update { it.copy(isRefreshing = false) }
                    showSnackbar(error)
                } else {
                    _state.update { GameDetailState(isLoading = false, error = error) }
                }
                return@launch
            }
            val game = gameRepository.getGame(event.gameId).firstSuccessOrErrorData()
            _state.update {
                event.toDetailState(user?.id, user?.name, Role.CLUB_MANAGER in user?.roles.orEmpty(), game)
            }

            // The roster is usable immediately. A refresh cancels downloads for the old roster.
            val slots = Semaphore(4)
            for (member in event.members.distinctBy { it.id }) {
                if (!member.hasAvatar) continue
                launch {
                    slots.withPermit { loadAvatar(member.id) }
                }
            }
        }
    }

    private suspend fun loadAvatar(userId: String) {
        val avatar = gameEventRepository.getMemberAvatar(screen.eventId, userId)
            .firstSuccessOrErrorData() ?: return
        _state.update { it.copy(avatars = it.avatars + (userId to avatar)) }
    }

    private fun GameEvent.toDetailState(
        userId: String?,
        userName: String?,
        manager: Boolean,
        game: Game?,
    ): GameDetailState {
        val isCompetition = type == GameEventType.SINGLE_TOURNAMENT ||
            type == GameEventType.CHAMPIONSHIP || type == GameEventType.LEAGUE
        val byId = members.associateBy { it.id }
        fun displayName(id: String) = byId[id]?.name?.takeIf { it.isNotBlank() }
            ?: userName?.takeIf { id == userId && it.isNotBlank() }
        val host = displayName(creatorId)
        val isCreator = creatorId == userId
        val isParticipant = userId != null && participants?.contains(userId) == true
        val isOpen = status == GameEventStatus.PLANNED
        return GameDetailState(
            isLoading = false,
            title = if (isCompetition) title else game?.name ?: title,
            status = status,
            canManage = type == GameEventType.REGULAR_GAME && (isCreator || manager),
            missingPlayers = (minParticipants - participantsCount).coerceAtLeast(0),
            resultType = game?.resultType,
            isCompetition = isCompetition,
            eventTypeLabel = when (type) {
                GameEventType.REGULAR_GAME -> null
                GameEventType.TOURNAMENT_GAME -> StringResource(R.string.event_type_tournament_game)
                GameEventType.SINGLE_TOURNAMENT -> StringResource(R.string.event_type_tournament)
                GameEventType.CHAMPIONSHIP -> StringResource(R.string.event_type_championship)
                GameEventType.LEAGUE -> StringResource(R.string.event_type_league)
            },
            hostLine = when {
                isCreator -> StringResource(R.string.games_hosted_by_you)
                host != null -> StringResource(R.string.game_detail_host, listOf(host))
                else -> StringResource(R.string.games_hosted_by_member)
            },
            hostId = creatorId,
            hostInitials = host.orEmpty().toInitials(),
            skillLabel = if (isCompetition) null else StringResource(R.string.games_skill_any),
            dateTimeLabel = startsAt?.let { start ->
                val end = durationMinutes?.let { start.plusSeconds(it * 60L) }
                if (end == null) start.toDateTimeLabel()
                else "${start.toDateTimeLabel()} – ${end.toDateTimeLabel()}"
            },
            tableNames = tables.map { it.name },
            tableNumber = tableNumber,
            playersLabel = StringResource(
                R.string.game_detail_players_joined,
                listOf(participantsCount.toString(), maxParticipants.toString()),
            ),
            players = participants.orEmpty().map { id ->
                val member = byId[id]
                val name = displayName(id)
                PlayerUi(
                    id = id,
                    name = name?.let { TextResource.DynamicString(it) }
                        ?: StringResource(R.string.game_detail_member),
                    initials = name.orEmpty().toInitials(),
                    level = member?.let { winsToLevelLabel(it.wins) },
                    winRateLabel = when {
                        !isOpen || member == null -> null
                        member.gamePlays == 0 -> StringResource(R.string.game_detail_no_plays)
                        else -> {
                            val percent = (100.0 * member.gameWins / member.gamePlays).roundToInt()
                            StringResource(R.string.game_detail_win_rate, listOf(percent.toString()))
                        }
                    },
                )
            },
            note = description?.takeIf(String::isNotBlank),
            action = when {
                !isOpen -> GameDetailAction.NONE
                isCreator -> GameDetailAction.CANCEL
                isParticipant -> GameDetailAction.LEAVE
                hasFreeSeats -> GameDetailAction.JOIN
                else -> GameDetailAction.NONE
            },
        )
    }

    private fun changeStatus(start: Boolean) {
        val current = _state.value
        if (current.isBusy) return
        val request = if (start) {
            if (!current.canStart) return
            gameEventRepository.start(screen.eventId)
        } else {
            if (!current.showFinish || !current.editingResults) return
            gameEventRepository.finish(screen.eventId, current.results() ?: return)
        }
        _state.update { it.copy(isActionInProgress = true) }
        viewModelScope.launch {
            val result = request.firstSuccessOrErrorResult()
            if (result is Result.Error) {
                _state.update { it.copy(isActionInProgress = false) }
                if (result.error is NetworkException.Conflict) {
                    showSnackbar(StringResource(R.string.play_changed))
                    load()
                } else if (start) {
                    showSnackbar(result.error.toLoadError())
                } else {
                    _state.update { it.copy(submitError = result.error.toLoadError()) }
                }
                return@launch
            }
            showSnackbar(StringResource(if (start) R.string.play_started else R.string.play_finished))
            load()
        }
    }

    private fun runPrimaryAction() {
        val current = _state.value
        if (current.isBusy) return
        val action = current.action
        if (action == GameDetailAction.NONE) return

        _state.update { it.copy(isActionInProgress = true) }
        viewModelScope.launch {
            val result = when (action) {
                GameDetailAction.JOIN -> gameEventRepository.join(screen.eventId)
                GameDetailAction.LEAVE -> gameEventRepository.leave(screen.eventId)
                GameDetailAction.CANCEL -> gameEventRepository.cancel(screen.eventId)
                GameDetailAction.NONE -> return@launch
            }.firstSuccessOrErrorResult()

            _state.update { it.copy(isActionInProgress = false) }
            if (result is Result.Error) {
                showSnackbar(
                    when (action) {
                        GameDetailAction.JOIN -> result.error.toJoinError()
                        GameDetailAction.LEAVE -> result.error.toLeaveError()
                        else -> result.error.toCancelError()
                    }
                )
                return@launch
            }
            showSnackbar(action.successMessage())
            load()
        }
    }

    private fun GameDetailAction.successMessage(): TextResource {
        if (_state.value.isCompetition) {
            val resource = when (this) {
                GameDetailAction.JOIN -> R.string.event_detail_joined
                GameDetailAction.LEAVE -> R.string.event_detail_left
                else -> R.string.event_detail_cancelled
            }
            return StringResource(resource)
        }
        return when (this) {
            GameDetailAction.JOIN -> StringResource(R.string.games_joined_message)
            GameDetailAction.LEAVE -> StringResource(R.string.game_detail_left_message)
            else -> StringResource(R.string.game_detail_cancelled_message)
        }
    }

    private fun showSnackbar(message: TextResource) {
        router.execute(ShowSnackbar(SnackbarScreenConfig { message(message) }))
    }
}
