package ru.gohasoft.wanderingtable.feature.main.screen.shell.content.home

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.firstSuccessOrErrorData
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Forward
import ru.gohasoft.wanderingtable.core.presentation.navigation.router.Router
import ru.gohasoft.wanderingtable.core.presentation.viewmodel.MviViewModel
import ru.gohasoft.wanderingtable.domain.auth.repository.AuthRepository
import ru.gohasoft.wanderingtable.domain.game.model.catalog.Game
import ru.gohasoft.wanderingtable.domain.game.model.event.GameEvent
import ru.gohasoft.wanderingtable.domain.game.model.event.GameEventStatus
import ru.gohasoft.wanderingtable.domain.game.repository.catalog.GameRepository
import ru.gohasoft.wanderingtable.domain.game.repository.event.GameEventRepository
import ru.gohasoft.wanderingtable.domain.news.model.NewsFeed
import ru.gohasoft.wanderingtable.domain.news.repository.NewsRepository
import ru.gohasoft.wanderingtable.domain.remoteui.repository.RemoteUiRepository
import ru.gohasoft.wanderingtable.feature.main.components.NewsDocumentState
import ru.gohasoft.wanderingtable.feature.main.mapper.byId
import ru.gohasoft.wanderingtable.feature.main.mapper.toGameEventUi
import ru.gohasoft.wanderingtable.feature.main.mapper.toLoadError
import ru.gohasoft.wanderingtable.feature.main.mapper.toNewsItemUi
import ru.gohasoft.wanderingtable.feature.main.screen.gamedetail.GameDetailScreen
import ru.gohasoft.wanderingtable.feature.main.screen.newsdetail.NewsDetailScreen
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.home.HomeEvent.OnNewsClick
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.home.HomeEvent.OnNextGameClick
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.home.HomeEvent.OnRetryClick
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.home.HomeEvent.OnSeeAllNewsClick

/**
 * Home is a read-only digest: the soonest play the user is in, and the club news feed.
 *
 * The three reads are combined rather than chained, because none of them depends on the others
 * once the session is known. Each is offline-first, so the screen paints from cache on the first
 * emission and repaints when the refresh lands — the spinner is only for a cold start, and a
 * failed refresh leaves the cached digest on screen instead of replacing it with an error.
 */
@HiltViewModel
internal class HomeViewModel @Inject constructor(
    private val router: Router,
    private val authRepository: AuthRepository,
    private val gameRepository: GameRepository,
    private val gameEventRepository: GameEventRepository,
    private val newsRepository: NewsRepository,
    remoteUiRepository: RemoteUiRepository,
) : MviViewModel<HomeState, HomeEvent, Unit>() {

    private val _state = MutableStateFlow(HomeState())
    override val state: StateFlow<HomeState> = _state.asStateFlow()

    /** The offline-first reads never complete, so a retry replaces the collection rather than
     *  stacking a second one on top of it. */
    private var loadJob: Job? = null
    private val newsRequest = MutableStateFlow(NewsRequest(0))
    private val documents = NewsCardDocuments(viewModelScope, remoteUiRepository) { variant, document ->
        _state.update { current ->
            val cards = if (document == null) current.cards - variant else current.cards + (variant to document)
            current.copy(cards = cards)
        }
    }

    init {
        load()
    }

    override fun onEvent(event: HomeEvent) {
        when (event) {
            is HomeEvent.OnCardShown -> documents.show(event.variant)
            is HomeEvent.OnCardHidden -> documents.hide(event.variant)
            OnNextGameClick -> navigateToNextGame()
            is OnNewsClick -> router.execute(Forward(NewsDetailScreen(newsId = event.newsId)))
            OnSeeAllNewsClick -> _state.update { it.copy(showAllNews = true) }
            is HomeEvent.OnLoadNewsPage -> loadNewsPage(event.page)
            HomeEvent.OnRefresh -> if (!_state.value.isRefreshing) load(refresh = true)
            OnRetryClick -> load()
        }
    }

    private fun navigateToNextGame() {
        val eventId = _state.value.nextGame?.id ?: return
        router.execute(Forward(GameDetailScreen(eventId = eventId)))
    }

    private fun loadNewsPage(page: Int) {
        val current = state.value
        if (!current.showAllNews || current.nextNewsPage != page ||
            current.isLoadingMore || current.isRefreshing
        ) return
        _state.update { it.copy(isLoadingMore = true, nextPageError = null) }
        newsRequest.value = NewsRequest(page)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun load(refresh: Boolean = false) {
        loadJob?.cancel()
        if (refresh) {
            _state.update { state -> state.copy(cards = state.cards.filterValues { it is NewsDocumentState.Ready }) }
            documents.refresh()
        }
        newsRequest.value = NewsRequest(0)
        loadJob = viewModelScope.launch {
            _state.update {
                it.copy(
                    isLoading = !refresh,
                    isRefreshing = refresh,
                    isLoadingMore = false,
                    nextPageError = null,
                    nextNewsPage = null,
                    error = null,
                )
            }

            val userId = authRepository.getSession().firstSuccessOrErrorData()?.user?.id
            val myGames = userId
                ?.let { gameEventRepository.getUserGames(it) }
                ?: flowOf(Result.Success(emptyList()))

            combine(
                gameRepository.getGames(),
                myGames,
                newsRequest.flatMapLatest { request ->
                    newsRepository.getNews(request.page).map { request to it }
                },
            ) { games, mine, (request, news) -> Digest(games, mine, request, news) }
                .collect { digest -> render(userId, digest) }
        }
    }

    /**
     * The feed is the screen's reason to exist, so only a feed with nothing to show — no cache and
     * a failed refresh — is an error state; a missing catalogue or schedule just leaves the hero
     * card out.
     */
    private fun render(userId: String?, digest: Digest) {
        if (digest.request !== newsRequest.value) return
        val appending = digest.request.page > 0
        if (appending && digest.news.isLoading) return
        val pending = digest.games is Result.Loading ||
            digest.myGames is Result.Loading ||
            digest.news is Result.Loading
        if (_state.value.isRefreshing && pending) return

        val feed = digest.news.data
        val failure = (digest.news as? Result.Error)?.error?.toLoadError()
        if (!appending && feed?.items.isNullOrEmpty() && !digest.news.isSuccess) {
            _state.update { current ->
                current.copy(
                    isRefreshing = false,
                    isLoading = digest.news is Result.Loading,
                    error = failure,
                )
            }
            return
        }

        val catalogue = digest.games.data.orEmpty().byId()
        val nextGame = digest.myGames.data.orEmpty().toNextGame()
        _state.update { current ->
            current.copy(
                isRefreshing = false,
                isLoading = false,
                isLoadingMore = false,
                nextNewsPage = if (appending && failure != null) digest.request.page else feed?.nextPage,
                nextPageError = failure.takeIf { appending },
                error = null,
                nextGame = nextGame?.toGameEventUi(
                    games = catalogue,
                    currentUserId = userId,
                    joinedEventIds = setOf(nextGame.id),
                ),
                news = feed?.items?.map { it.toNewsItemUi(currentUserId = userId) } ?: current.news,
            )
        }
    }

    /** A retry of the same page must start a new collection and ignore the previous result. */
    private class NewsRequest(val page: Int)

    private data class Digest(
        val games: Result<List<Game>>,
        val myGames: Result<List<GameEvent>>,
        val request: NewsRequest,
        val news: Result<NewsFeed>,
    )

    /** `GET /users/{id}/games` comes back newest-first; Home wants the soonest one still ahead. */
    private fun List<GameEvent>.toNextGame(now: Instant = Instant.now()): GameEvent? = this
        .filter { it.status == GameEventStatus.PLANNED }
        .filter { event -> event.startsAt?.isAfter(now) ?: false }
        .minByOrNull { requireNotNull(it.startsAt) }
}
