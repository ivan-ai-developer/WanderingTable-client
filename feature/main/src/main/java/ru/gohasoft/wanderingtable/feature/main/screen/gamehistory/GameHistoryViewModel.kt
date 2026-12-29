package ru.gohasoft.wanderingtable.feature.main.screen.gamehistory

import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.firstSuccessOrErrorResult
import ru.gohasoft.wanderingtable.core.domain.orUnknownErrorResult
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Back
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Forward
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.ShowSnackbar
import ru.gohasoft.wanderingtable.core.presentation.navigation.router.Router
import ru.gohasoft.wanderingtable.core.presentation.utils.SnackbarScreenConfig
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource
import ru.gohasoft.wanderingtable.core.presentation.viewmodel.MviViewModel
import ru.gohasoft.wanderingtable.domain.game.model.catalog.Game
import ru.gohasoft.wanderingtable.domain.game.model.event.GameEvent
import ru.gohasoft.wanderingtable.domain.game.model.history.GameHistoryPage
import ru.gohasoft.wanderingtable.domain.game.repository.catalog.GameRepository
import ru.gohasoft.wanderingtable.domain.game.repository.event.GameEventRepository
import ru.gohasoft.wanderingtable.feature.main.mapper.byId
import ru.gohasoft.wanderingtable.feature.main.mapper.toGameHistoryItemUi
import ru.gohasoft.wanderingtable.feature.main.mapper.toLoadError
import ru.gohasoft.wanderingtable.feature.main.screen.gamedetail.GameDetailScreen

@HiltViewModel(assistedFactory = GameHistoryViewModel.Factory::class)
internal class GameHistoryViewModel @AssistedInject constructor(
    @Assisted private val screen: GameHistoryScreen,
    private val router: Router,
    private val events: GameEventRepository,
    games: GameRepository,
) : MviViewModel<GameHistoryState, GameHistoryEvent, Unit>() {

    @AssistedFactory
    interface Factory {
        fun create(screen: GameHistoryScreen): GameHistoryViewModel
    }

    private val _state = MutableStateFlow(GameHistoryState())
    override val state = _state.asStateFlow()

    private val history = linkedMapOf<String, GameEvent>()
    private var catalogue = emptyMap<String, Game>()
    private var pageJob: Job? = null

    init {
        viewModelScope.launch {
            games.getGames().collect { result ->
                val updated = result.data?.byId() ?: return@collect
                if (updated != catalogue) {
                    catalogue = updated
                    _state.update { it.copy(games = history.values.map { game -> game.toGameHistoryItemUi(updated) }) }
                }
            }
        }
        load(0)
    }

    override fun onEvent(event: GameHistoryEvent) {
        val current = state.value
        when (event) {
            GameHistoryEvent.OnBackClick -> router.execute(Back())
            is GameHistoryEvent.OnGameClick -> router.execute(Forward(GameDetailScreen(event.eventId)))
            GameHistoryEvent.OnRefresh -> if (!current.isLoading && !current.isRefreshing) load(0, refresh = true)
            GameHistoryEvent.OnRetryClick -> if (current.error != null) load(0)
            is GameHistoryEvent.OnLoadPage -> if (event.page == current.nextPage &&
                !current.isLoadingMore && !current.isRefreshing
            ) {
                load(event.page)
            }
        }
    }

    private fun load(page: Int, refresh: Boolean = false) {
        pageJob?.cancel()
        _state.update {
            it.copy(
                isLoading = page == 0 && !refresh,
                isRefreshing = refresh,
                isLoadingMore = page > 0,
                error = null,
                nextPageError = null,
            )
        }
        pageJob = viewModelScope.launch {
            val result = events.getGameHistory(screen.userId, page).firstSuccessOrErrorResult { emission ->
                // Paint the cached first page immediately, without requesting page 2 until it settles.
                if (page == 0 && !refresh && emission is Result.Loading) {
                    emission.data?.takeIf { it.games.isNotEmpty() }?.let { cached ->
                        showPage(0, cached.copy(nextPage = null))
                    }
                }
            }.orUnknownErrorResult()

            val data = result.data
            if (result is Result.Error && (refresh || data == null || data.games.isEmpty())) {
                showError(page, result.error.toLoadError())
            } else if (data != null) {
                showPage(page, data)
            }
        }
    }

    private fun showPage(page: Int, data: GameHistoryPage) {
        if (page == 0) history.clear()
        // A newly finished game can shift a row from the previous page onto this one.
        val additions = data.games.filter { history.putIfAbsent(it.id, it) == null }
            .map { it.toGameHistoryItemUi(catalogue) }
        _state.update { current ->
            GameHistoryState(
                games = if (page == 0) additions else current.games + additions,
                nextPage = data.nextPage,
                isLoading = false,
            )
        }
    }

    private fun showError(page: Int, error: TextResource) {
        if (page > 0) {
            _state.update { it.copy(isLoadingMore = false, nextPageError = error) }
        } else if (history.isEmpty()) {
            _state.update { GameHistoryState(isLoading = false, error = error) }
        } else {
            _state.update { it.copy(isRefreshing = false) }
            router.execute(ShowSnackbar(SnackbarScreenConfig { message(error) }))
        }
    }
}
