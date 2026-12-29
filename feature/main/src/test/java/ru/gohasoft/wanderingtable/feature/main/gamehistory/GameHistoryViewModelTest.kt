package ru.gohasoft.wanderingtable.feature.main.gamehistory

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Back
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Forward
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.ShowSnackbar
import ru.gohasoft.wanderingtable.domain.game.model.event.GameEventStatus
import ru.gohasoft.wanderingtable.domain.game.model.event.GameEventType
import ru.gohasoft.wanderingtable.domain.game.model.history.GameHistoryPage
import ru.gohasoft.wanderingtable.feature.main.fake.FakeGameEventRepository
import ru.gohasoft.wanderingtable.feature.main.fake.FakeGameRepository
import ru.gohasoft.wanderingtable.feature.main.fake.FakeRouter
import ru.gohasoft.wanderingtable.feature.main.fake.TestGameEvents
import ru.gohasoft.wanderingtable.feature.main.screen.gamehistory.GameHistoryEvent
import ru.gohasoft.wanderingtable.feature.main.screen.gamehistory.GameHistoryScreen
import ru.gohasoft.wanderingtable.feature.main.screen.gamehistory.GameHistoryViewModel

@OptIn(ExperimentalCoroutinesApi::class)
class GameHistoryViewModelTest {
    private val router = FakeRouter()
    private val events = FakeGameEventRepository()
    private val games = FakeGameRepository()
    private val first = TestGameEvents.event("first", status = GameEventStatus.FINISHED)
    private val second = first.copy(id = "second", type = GameEventType.TOURNAMENT_GAME)
    private val page = GameHistoryPage(listOf(first), nextPage = 1)

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        events.history[0] = flowOf(Result.Success(page))
        games.games = listOf(TestGameEvents.game(name = "Chess"))
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = GameHistoryViewModel(GameHistoryScreen("player"), router, events, games)

    @Test
    fun `one request per page skips overlaps and stops at the last page`() = runTest {
        val more = MutableStateFlow<Result<GameHistoryPage>>(Result.Loading())
        events.history[1] = more
        val vm = viewModel()
        assertThat(events.historyRequests).containsExactly("player" to 0)
        vm.state.test {
            assertThat(awaitItem().games.single().title).isEqualTo("Chess")
            vm.onEvent(GameHistoryEvent.OnLoadPage(1))
            vm.onEvent(GameHistoryEvent.OnLoadPage(1))
            assertThat(awaitItem().isLoadingMore).isTrue()
            more.value = Result.Success(GameHistoryPage(listOf(first, second), null))
            val final = awaitItem()
            assertThat(final.games.map { it.id }).containsExactly("first", "second")
            assertThat(final.games.last().isTournamentGame).isTrue()
            assertThat(final.nextPage).isNull()
            assertThat(final.isLoadingMore).isFalse()
            vm.onEvent(GameHistoryEvent.OnLoadPage(2))
            assertThat(events.historyRequests).containsExactly("player" to 0, "player" to 1)
        }
    }

    @Test
    fun `failed next page keeps visible games and retries the same page`() = runTest {
        events.history[1] = flowOf(Result.Error(NetworkException.NoInternet()))
        val vm = viewModel()
        vm.onEvent(GameHistoryEvent.OnLoadPage(1))
        assertThat(vm.state.value.games.single().id).isEqualTo("first")
        assertThat(vm.state.value.nextPageError).isNotNull()
        assertThat(vm.state.value.error).isNull()
        events.history[1] = flowOf(Result.Success(GameHistoryPage(listOf(second), null)))
        vm.onEvent(GameHistoryEvent.OnLoadPage(1))
        assertThat(vm.state.value.nextPageError).isNull()
        assertThat(vm.state.value.games.map { it.id }).containsExactly("first", "second")
        assertThat(events.historyRequests.map { it.second }).containsExactly(0, 1, 1)
    }

    @Test
    fun `refresh cancels outstanding append and starts over from page zero`() = runTest {
        val pending = MutableStateFlow<Result<GameHistoryPage>>(Result.Loading())
        events.history[1] = pending
        val vm = viewModel()
        vm.onEvent(GameHistoryEvent.OnLoadPage(1))
        events.history[0] = flowOf(Result.Success(GameHistoryPage(listOf(second), null)))
        vm.onEvent(GameHistoryEvent.OnRefresh)
        pending.value = Result.Success(page)
        assertThat(vm.state.value.games.single().id).isEqualTo("second")
        assertThat(vm.state.value.isRefreshing).isFalse()
        assertThat(vm.state.value.nextPage).isNull()
        assertThat(events.historyRequests.map { it.second }).containsExactly(0, 1, 0)
    }

    @Test
    fun `cached history survives offline refresh even without catalogue names`() = runTest {
        val pending = MutableStateFlow<Result<GameHistoryPage>>(Result.Loading(page))
        events.history[0] = pending
        games.getGamesResult = Result.Error(NetworkException.NoInternet())
        val vm = viewModel()
        assertThat(vm.state.value.games.single().title).isEqualTo(first.title)
        assertThat(vm.state.value.isLoading).isFalse()
        pending.value = Result.Error(NetworkException.NoInternet(), page)
        assertThat(vm.state.value.nextPage).isEqualTo(1)
        vm.onEvent(GameHistoryEvent.OnRefresh)
        assertThat(vm.state.value.games.single().id).isEqualTo(first.id)
        assertThat(router.executedCommands.single()).isInstanceOf(ShowSnackbar::class)
    }

    @Test
    fun `retry replaces a cold failure with the empty history state`() = runTest {
        events.history[0] = flowOf(Result.Error(NetworkException.NoInternet()))
        val vm = viewModel()
        assertThat(vm.state.value.error).isNotNull()
        events.history[0] = flowOf(Result.Success(GameHistoryPage(emptyList(), null)))
        vm.onEvent(GameHistoryEvent.OnRetryClick)
        assertThat(vm.state.value.error).isNull()
        assertThat(vm.state.value.games).isEmpty()
        assertThat(vm.state.value.isLoading).isFalse()
    }

    @Test
    fun `history rows open game details and back returns to the profile`() = runTest {
        val vm = viewModel()
        vm.onEvent(GameHistoryEvent.OnGameClick(first.id))
        assertThat(router.executedCommands.single()).isInstanceOf(Forward::class)
        vm.onEvent(GameHistoryEvent.OnBackClick)
        assertThat(router.executedCommands.last()).isInstanceOf(Back::class)
    }
}
