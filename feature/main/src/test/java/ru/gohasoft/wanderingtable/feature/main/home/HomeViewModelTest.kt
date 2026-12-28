package ru.gohasoft.wanderingtable.feature.main.home

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.exception.NetworkException
import ru.gohasoft.wanderingtable.core.domain.model.Session
import ru.gohasoft.wanderingtable.core.domain.model.event.GameEventStatus
import ru.gohasoft.wanderingtable.core.domain.model.news.NewsFeed
import ru.gohasoft.wanderingtable.core.domain.model.remoteui.RemoteUiVariant
import ru.gohasoft.wanderingtable.core.domain.model.user.User
import ru.gohasoft.wanderingtable.core.domain.repository.RemoteUiRepository
import ru.gohasoft.wanderingtable.feature.main.components.NewsDocumentState
import ru.gohasoft.wanderingtable.feature.main.fake.FakeAuthRepository
import ru.gohasoft.wanderingtable.feature.main.fake.FakeGameEventRepository
import ru.gohasoft.wanderingtable.feature.main.fake.FakeGameRepository
import ru.gohasoft.wanderingtable.feature.main.fake.FakeNewsRepository
import ru.gohasoft.wanderingtable.feature.main.fake.FakeRouter
import ru.gohasoft.wanderingtable.feature.main.fake.TestGameEvents
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.home.HomeEvent
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.home.HomeViewModel

class HomeViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var router: FakeRouter
    private lateinit var authRepository: FakeAuthRepository
    private lateinit var gameRepository: FakeGameRepository
    private lateinit var gameEventRepository: FakeGameEventRepository
    private lateinit var newsRepository: FakeNewsRepository

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        router = FakeRouter()
        authRepository = FakeAuthRepository().apply {
            getSessionResult = Result.Success(
                Session(User(id = "me", name = "Me", email = "me@example.com"))
            )
        }
        gameRepository = FakeGameRepository().apply { games = listOf(TestGameEvents.game()) }
        gameEventRepository = FakeGameEventRepository()
        newsRepository = FakeNewsRepository()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the hero card shows the soonest upcoming play, not the newest one`() = runTest {
        gameEventRepository.userGames = listOf(
            TestGameEvents.event(id = "later", startsAt = TestGameEvents.NOW.plusSeconds(7200)),
            TestGameEvents.event(id = "sooner", startsAt = TestGameEvents.NOW.plusSeconds(3600)),
        )

        val viewModel = createViewModel()

        assertThat(viewModel.state.value.nextGame?.id).isEqualTo("sooner")
    }

    @Test
    fun `plays already in the past are not offered as the next game`() = runTest {
        gameEventRepository.userGames = listOf(
            TestGameEvents.event(id = "past", startsAt = TestGameEvents.NOW.minusSeconds(3600)),
        )

        val viewModel = createViewModel()

        assertThat(viewModel.state.value.nextGame).isNull()
    }

    @Test
    fun `a cancelled play is not the next game`() = runTest {
        gameEventRepository.userGames = listOf(
            TestGameEvents.event(id = "cancelled", status = GameEventStatus.CANCELLED),
        )

        val viewModel = createViewModel()

        assertThat(viewModel.state.value.nextGame).isNull()
    }

    @Test
    fun `only three posts show until see all is tapped`() = runTest {
        newsRepository.news = List(5) { index -> TestGameEvents.news(id = "n$index") }

        val viewModel = createViewModel()

        assertThat(viewModel.state.value.visibleNews).hasSize(3)

        viewModel.onEvent(HomeEvent.OnSeeAllNewsClick)

        assertThat(viewModel.state.value.visibleNews).hasSize(5)
    }

    @Test
    fun `only the expanded feed loads another page and repeated events are ignored`() = runTest {
        val first = List(3) { TestGameEvents.news(id = "post-$it") }
        val pending = MutableStateFlow<Result<NewsFeed>>(Result.Loading())
        newsRepository.getNewsResult = Result.Success(NewsFeed(first, nextPage = 1))
        newsRepository.pages[1] = pending
        val viewModel = createViewModel()
        val loadMore = HomeEvent.OnLoadNewsPage(1)

        assertThat(viewModel.state.value.canShowAllNews).isTrue()
        viewModel.onEvent(loadMore)
        assertThat(newsRepository.requestedPages).containsExactly(0)
        viewModel.onEvent(HomeEvent.OnSeeAllNewsClick)
        viewModel.onEvent(loadMore)
        viewModel.onEvent(loadMore)
        assertThat(viewModel.state.value.isLoadingMore).isTrue()
        assertThat(viewModel.state.value.visibleNews).hasSize(3)

        val all = first + TestGameEvents.news(id = "older")
        pending.value = Result.Success(NewsFeed(all, nextPage = null))
        viewModel.onEvent(loadMore)
        assertThat(newsRepository.requestedPages).containsExactly(0, 1)
        assertThat(viewModel.state.value.isLoadingMore).isFalse()
        assertThat(viewModel.state.value.visibleNews.map { it.id }).isEqualTo(all.map { it.id })
        assertThat(viewModel.state.value.nextNewsPage).isNull()
    }

    @Test
    fun `a failed next page leaves the list visible and retries the same page`() = runTest {
        val first = List(4) { TestGameEvents.news(id = "post-$it") }
        newsRepository.getNewsResult = Result.Success(NewsFeed(first, nextPage = 1))
        newsRepository.pages[1] = flowOf(Result.Error(NetworkException.NoInternet()))
        val viewModel = createViewModel()
        viewModel.onEvent(HomeEvent.OnSeeAllNewsClick)
        viewModel.onEvent(HomeEvent.OnLoadNewsPage(1))

        assertThat(viewModel.state.value.nextPageError).isNotNull()
        assertThat(viewModel.state.value.error).isNull()
        assertThat(viewModel.state.value.visibleNews).hasSize(4)
        val all = first + TestGameEvents.news(id = "older")
        newsRepository.pages[1] = flowOf(Result.Success(NewsFeed(all, nextPage = 2)))
        viewModel.onEvent(HomeEvent.OnLoadNewsPage(1))
        viewModel.onEvent(HomeEvent.OnLoadNewsPage(1))

        assertThat(newsRepository.requestedPages).containsExactly(0, 1, 1)
        assertThat(viewModel.state.value.nextNewsPage).isEqualTo(2)
        assertThat(viewModel.state.value.nextPageError).isNull()
        assertThat(viewModel.state.value.visibleNews).hasSize(5)
    }

    @Test
    fun `refresh cancels a pending page and starts again from the first page`() = runTest {
        val first = NewsFeed(listOf(TestGameEvents.news(id = "old")), nextPage = 1)
        newsRepository.getNewsResult = Result.Success(first)
        val pending = MutableStateFlow<Result<NewsFeed>>(Result.Loading(first))
        newsRepository.pages[1] = pending
        val viewModel = createViewModel()
        viewModel.onEvent(HomeEvent.OnSeeAllNewsClick)
        viewModel.onEvent(HomeEvent.OnLoadNewsPage(1))
        newsRepository.getNewsResult = Result.Success(NewsFeed(listOf(TestGameEvents.news(id = "new")), null))

        viewModel.onEvent(HomeEvent.OnRefresh)
        pending.value = Result.Success(first)

        assertThat(newsRepository.requestedPages).containsExactly(0, 1, 0)
        assertThat(viewModel.state.value.news.single().id).isEqualTo("new")
        assertThat(viewModel.state.value.nextNewsPage).isNull()
        assertThat(viewModel.state.value.isLoadingMore).isFalse()
    }

    /** The schedule is a nice-to-have on Home; only a broken feed turns the screen into an error. */
    @Test
    fun `a failed schedule still renders the news feed`() = runTest {
        newsRepository.news = listOf(TestGameEvents.news())
        gameEventRepository.getUserGamesResult = Result.Error(NetworkException.ServerError())

        val viewModel = createViewModel()

        assertThat(viewModel.state.value.nextGame).isNull()

        assertThat(viewModel.state.value.error).isNull()
        assertThat(viewModel.state.value.news).hasSize(1)
    }

    @Test
    fun `a failed feed with nothing cached is an error state`() = runTest {
        newsRepository.getNewsResult = Result.Error(NetworkException.NoInternet(), NewsFeed(emptyList(), null))

        val viewModel = createViewModel()

        assertThat(viewModel.state.value.error).isNotNull()
    }

    /** Offline with a cached feed shows the cached feed, not the error screen. */
    @Test
    fun `a failed refresh keeps the cached feed on screen`() = runTest {
        newsRepository.getNewsResult = Result.Error(
            error = NetworkException.NoInternet(),
            data = NewsFeed(listOf(TestGameEvents.news()), nextPage = null),
        )

        val viewModel = createViewModel()

        assertThat(viewModel.state.value.error).isNull()
        assertThat(viewModel.state.value.news).hasSize(1)
        assertThat(viewModel.state.value.isLoading).isFalse()
    }

    @Test
    fun `refresh replaces the schedule and excludes cancelled games`() = runTest {
        val old = TestGameEvents.event(id = "old")
        gameEventRepository.userGames = listOf(old)
        val viewModel = createViewModel()
        gameEventRepository.userGames = listOf(
            old.copy(status = GameEventStatus.CANCELLED),
            TestGameEvents.event(id = "new", startsAt = TestGameEvents.NOW.plusSeconds(7200)),
        )

        viewModel.onEvent(HomeEvent.OnRefresh)

        assertThat(viewModel.state.value.nextGame?.id).isEqualTo("new")
        assertThat(viewModel.state.value.isRefreshing).isEqualTo(false)
    }

    private val requests = mutableListOf<RemoteUiVariant>()
    private val active = mutableSetOf<RemoteUiVariant>()
    private val document by lazy { File(requireNotNull(System.getProperty("support.testDocument"))).readBytes() }
    private val remoteUi = object : RemoteUiRepository {
        override fun <T : Any> getDocument(variant: RemoteUiVariant, decode: (ByteArray) -> T?): Flow<Result<T>> = flow {
            requests += variant
            active += variant
            try {
                when (variant.id) {
                    "pending" -> emit(Result.Loading())
                    "cached" -> emit(Result.Loading(decode(document)))
                    "offline" -> emit(Result.Error(NetworkException.NoInternet(), decode(document)))
                    "missing" -> emit(Result.Error(NetworkException.NotFound()))
                    "broken" -> emit(Result.Success(decode(byteArrayOf(1))))
                    else -> emit(Result.Success(decode(document)))
                }
                awaitCancellation()
            } finally {
                active -= variant
            }
        }
    }

    @Test
    fun `two rows share one request but get separate players and refresh retries once`() = runTest {
        newsRepository.news = List(3) { TestGameEvents.news(id = "n$it").copy(cardDocumentId = "card") }
        val vm = createViewModel()
        val card = RemoteUiVariant("card", "ru-RU", false)
        assertThat(vm.state.value.news.first().cardDocumentId).isEqualTo("card")
        assertThat(requests).hasSize(0)
        vm.onEvent(HomeEvent.OnCardShown(card))
        vm.onEvent(HomeEvent.OnCardShown(card))
        vm.onEvent(HomeEvent.OnCardHidden(card))
        val source = (vm.state.value.cards.getValue(card) as NewsDocumentState.Ready).source
        val first = requireNotNull(source.newDocument())
        val second = requireNotNull(source.newDocument())
        assertThat(first === second).isFalse()
        assertThat(requests).containsExactly(card)
        vm.onEvent(HomeEvent.OnRefresh)
        assertThat(requests).containsExactly(card, card)
        vm.onEvent(HomeEvent.OnCardHidden(card))
    }

    @Test
    fun `bad components leave native rows and do not block other variants`() = runTest {
        val vm = createViewModel()
        val variant = RemoteUiVariant("card", "en", false)
        val variants = listOf(variant, variant.copy(dark = true), variant.copy(language = "ru"))
        for (request in variants + listOf(variant.copy(id = "missing"), variant.copy(id = "broken"))) {
            vm.onEvent(HomeEvent.OnCardShown(request))
            vm.onEvent(HomeEvent.OnCardHidden(request))
            vm.onEvent(HomeEvent.OnCardShown(request))
        }
        assertThat(requests).hasSize(5)
        val cards = vm.state.value.cards
        assertThat(cards.filterValues { it is NewsDocumentState.Ready }.keys).isEqualTo(variants.toSet())
        assertThat(cards[variant.copy(id = "missing")]).isEqualTo(NewsDocumentState.Fallback)
        assertThat(cards[variant.copy(id = "broken")]).isEqualTo(NewsDocumentState.Fallback)
        assertThat(vm.state.value.error).isNull()
    }

    @Test
    fun `cold cards wait while cached cards render during loading and offline`() = runTest {
        val vm = createViewModel()
        fun show(id: String): NewsDocumentState {
            val variant = RemoteUiVariant(id, "ru", true)
            vm.onEvent(HomeEvent.OnCardShown(variant))
            return vm.state.value.cards.getValue(variant)
        }
        assertThat(show("pending")).isEqualTo(NewsDocumentState.Loading)
        assertThat(show("cached") is NewsDocumentState.Ready).isTrue()
        assertThat(show("offline") is NewsDocumentState.Ready).isTrue()
    }

    @Test
    fun `scrolling retains only four offscreen requests and never evicts a visible row`() = runTest {
        val vm = createViewModel()
        val pinned = RemoteUiVariant("pinned", "en", false)
        vm.onEvent(HomeEvent.OnCardShown(pinned))
        repeat(30) {
            val variant = pinned.copy(id = "card-$it")
            vm.onEvent(HomeEvent.OnCardShown(variant))
            vm.onEvent(HomeEvent.OnCardHidden(variant))
        }
        assertThat(active).hasSize(5)
        assertThat(vm.state.value.cards).hasSize(5)
        assertThat(vm.state.value.cards[pinned]).isNotNull()
        vm.onEvent(HomeEvent.OnCardShown(pinned.copy(id = "card-29")))
        assertThat(requests).hasSize(31)
    }

    private fun createViewModel() = HomeViewModel(
        router = router,
        authRepository = authRepository,
        gameRepository = gameRepository,
        gameEventRepository = gameEventRepository,
        newsRepository = newsRepository,
        remoteUiRepository = remoteUi,
    )
}
