package ru.gohasoft.wanderingtable.feature.main.createrequest

import androidx.lifecycle.SavedStateHandle
import ru.gohasoft.wanderingtable.core.domain.model.event.TableReservation
import assertk.assertThat
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.exception.NetworkException
import ru.gohasoft.wanderingtable.feature.main.fake.FakeClubTableRepository
import ru.gohasoft.wanderingtable.feature.main.fake.FakeGameEventRepository
import ru.gohasoft.wanderingtable.feature.main.fake.FakeGameRepository
import ru.gohasoft.wanderingtable.feature.main.fake.FakeRouter
import ru.gohasoft.wanderingtable.feature.main.fake.TestGameEvents
import ru.gohasoft.wanderingtable.feature.main.screen.createrequest.CreateRequestEvent
import ru.gohasoft.wanderingtable.feature.main.screen.createrequest.CreateRequestViewModel
import ru.gohasoft.wanderingtable.feature.main.screen.createrequest.SkillLevelUi

class CreateRequestViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var router: FakeRouter
    private lateinit var gameRepository: FakeGameRepository
    private val tableRepository = FakeClubTableRepository()
    private lateinit var gameEventRepository: FakeGameEventRepository

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        router = FakeRouter()
        gameRepository = FakeGameRepository().apply { games = listOf(TestGameEvents.game()) }
        gameEventRepository = FakeGameEventRepository()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `submitting without a game shows an error and posts nothing`() = runTest {
        val viewModel = createViewModel()

        viewModel.onEvent(CreateRequestEvent.OnSubmitClick)

        assertThat(gameEventRepository.createdRequests).isEmpty()
        assertThat(viewModel.state.value.formError).isNotNull()
    }

    /**
     * The table has a separate field and must not be appended to the note.
     */
    @Test
    fun `multiple table IDs are posted and skill level stays local`() = runTest {
        val viewModel = createViewModel()
        viewModel.onEvent(CreateRequestEvent.OnGameSelected("g1"))
        viewModel.onEvent(CreateRequestEvent.OnPlayersIncrement)
        viewModel.onEvent(CreateRequestEvent.OnSkillSelected(SkillLevelUi.EXPERT))
        viewModel.onEvent(CreateRequestEvent.OnTableFieldClick)
        viewModel.onEvent(CreateRequestEvent.OnTablePicked("a"))
        viewModel.onEvent(CreateRequestEvent.OnTablePicked("b"))
        viewModel.onEvent(CreateRequestEvent.OnTablePickerDismissed)
        viewModel.onEvent(CreateRequestEvent.OnNoteChanged("Beginners welcome"))

        viewModel.onEvent(CreateRequestEvent.OnSubmitClick)

        val posted = gameEventRepository.createdRequests.single()
        assertThat(posted.gameId).isEqualTo("g1")
        assertThat(posted.tableIds).isEqualTo(listOf("a", "b"))
        assertThat(posted.description).isEqualTo("Beginners welcome")
        assertThat(posted.title).isEqualTo("Settlers of Catan")
    }

    @Test
    fun `the selected player count includes the host and the game sets the minimum`() = runTest {
        val viewModel = createViewModel()
        viewModel.onEvent(CreateRequestEvent.OnGameSelected("g1"))
        repeat(2) { viewModel.onEvent(CreateRequestEvent.OnPlayersIncrement) }

        viewModel.onEvent(CreateRequestEvent.OnSubmitClick)

        val posted = gameEventRepository.createdRequests.single()
        assertThat(posted.minParticipants).isEqualTo(2)
        assertThat(posted.maxParticipants).isEqualTo(3)
    }

    @Test
    fun `a player count below the game minimum keeps the draft and posts nothing`() = runTest {
        val savedStateHandle = SavedStateHandle()
        val viewModel = createViewModel(savedStateHandle)
        viewModel.onEvent(CreateRequestEvent.OnGameSelected("g1"))
        viewModel.onEvent(CreateRequestEvent.OnNoteChanged("Bring snacks"))

        viewModel.onEvent(CreateRequestEvent.OnSubmitClick)

        assertThat(gameEventRepository.createdRequests).isEmpty()
        assertThat(viewModel.state.value.formError).isNotNull()
        assertThat(savedStateHandle.get<String>("draft_note")).isEqualTo("Bring snacks")
    }

    @Test
    fun `a seat count the game cannot hold is rejected before the request goes out`() = runTest {
        gameRepository.games = listOf(TestGameEvents.game(minPlayers = 2, maxPlayers = 2))

        val viewModel = createViewModel()
        viewModel.onEvent(CreateRequestEvent.OnGameSelected("g1"))
        repeat(times = 3) { viewModel.onEvent(CreateRequestEvent.OnPlayersIncrement) }

        viewModel.onEvent(CreateRequestEvent.OnSubmitClick)

        assertThat(gameEventRepository.createdRequests).isEmpty()
        assertThat(viewModel.state.value.formError).isNotNull()
    }

    @Test
    fun `the players stepper never drops below one`() = runTest {
        val viewModel = createViewModel()

        repeat(times = 3) { viewModel.onEvent(CreateRequestEvent.OnPlayersDecrement) }

        assertThat(viewModel.state.value.playersNeeded).isEqualTo(1)
    }

    @Test
    fun `the draft is mirrored into saved state so it survives process death`() = runTest {
        val savedStateHandle = SavedStateHandle()
        val viewModel = createViewModel(savedStateHandle)
        viewModel.onEvent(CreateRequestEvent.OnGameSelected("g1"))
        viewModel.onEvent(CreateRequestEvent.OnNoteChanged("Bring snacks"))

        val restored = createViewModel(savedStateHandle)

        assertThat(restored.state.value.selectedGameId).isEqualTo("g1")
        assertThat(restored.state.value.note).isEqualTo("Bring snacks")
    }

    @Test
    fun `a posted request clears the draft`() = runTest {
        val savedStateHandle = SavedStateHandle()
        val viewModel = createViewModel(savedStateHandle)
        viewModel.onEvent(CreateRequestEvent.OnGameSelected("g1"))
        viewModel.onEvent(CreateRequestEvent.OnPlayersIncrement)
        viewModel.onEvent(CreateRequestEvent.OnNoteChanged("Bring snacks"))

        viewModel.onEvent(CreateRequestEvent.OnSubmitClick)

        assertThat(gameEventRepository.createdRequests.single().tableIds).isEmpty()
        assertThat(gameEventRepository.createdRequests.single().maxParticipants).isEqualTo(2)
        assertThat(savedStateHandle.get<String>("draft_note")).isNull()
    }

    @Test
    fun `another refresh removes a table that is no longer available`() = runTest {
        val vm = createViewModel()
        vm.onEvent(CreateRequestEvent.OnTableFieldClick)
        vm.onEvent(CreateRequestEvent.OnTablePicked("a"))
        assertThat(vm.state.value.tableIds).isEqualTo(setOf("a"))
        tableRepository.tables = emptyList()
        tableRepository.refresh()
        assertThat(vm.state.value.tableIds).isEmpty()
        assertThat(vm.state.value.selectionChanged).isEqualTo(true)
    }

    @Test
    fun `on conflict the draft keeps available tables and the note without reposting`() = runTest {
        val saved = SavedStateHandle()
        val vm = createViewModel(saved)
        vm.onEvent(CreateRequestEvent.OnGameSelected("g1"))
        vm.onEvent(CreateRequestEvent.OnPlayersIncrement)
        vm.onEvent(CreateRequestEvent.OnNoteChanged("Evening"))
        vm.onEvent(CreateRequestEvent.OnTableFieldClick)
        vm.onEvent(CreateRequestEvent.OnTablePicked("a"))
        vm.onEvent(CreateRequestEvent.OnTablePicked("b"))
        vm.onEvent(CreateRequestEvent.OnTablePickerDismissed)
        tableRepository.tables = tableRepository.tables.filterNot { it.id == "a" }
        gameEventRepository.createResult = Result.Error(NetworkException.Conflict())
        vm.onEvent(CreateRequestEvent.OnSubmitClick)

        assertThat(vm.state.value.isTablePickerVisible).isEqualTo(true)
        assertThat(vm.state.value.selectionChanged).isEqualTo(true)
        assertThat(vm.state.value.tableIds).isEqualTo(setOf("b"))
        assertThat(gameEventRepository.createdRequests.size).isEqualTo(1)
        val restored = createViewModel(saved)
        assertThat(restored.state.value.tableIds).isEqualTo(setOf("b"))
        assertThat(restored.state.value.note).isEqualTo("Evening")
        assertThat(tableRepository.freeOnlyRequested).isEqualTo(false)
    }

    @Test
    fun `a duration change rechecks selected tables and survives restore and publication`() = runTest {
        val saved = SavedStateHandle()
        val vm = createViewModel(saved)
        vm.onEvent(CreateRequestEvent.OnGameSelected("g1"))
        vm.onEvent(CreateRequestEvent.OnPlayersIncrement)
        vm.onEvent(CreateRequestEvent.OnTableFieldClick)
        vm.onEvent(CreateRequestEvent.OnTablePicked("a"))
        vm.onEvent(CreateRequestEvent.OnTablePickerDismissed)
        tableRepository.tables = emptyList()
        vm.onEvent(CreateRequestEvent.DurationSelected(135))
        vm.onEvent(CreateRequestEvent.DurationSelected(0))
        val start = vm.state.value.start
        assertThat(tableRepository.interval).isEqualTo(start to start.plusSeconds(135 * 60L))
        assertThat(vm.state.value.tableIds).isEmpty()
        assertThat(vm.state.value.selectionChanged).isEqualTo(true)
        val restored = createViewModel(saved)
        restored.onEvent(CreateRequestEvent.OnSubmitClick)
        assertThat(gameEventRepository.createdRequests.single().durationMinutes).isEqualTo(135)
    }

    @Test
    fun `picker keeps all conflicts visible and only allows free tables`() = runTest {
        val vm = createViewModel()
        val start = vm.state.value.start
        val first = TableReservation("1", "a", "event", "Chess", false, start.minusSeconds(600), start.plusSeconds(60))
        val next = TableReservation("2", "a", "service", null, true, start.plusSeconds(600), null)
        val all = tableRepository.tables
        tableRepository.tables = listOf(all.first().copy(reservations = listOf(first, next)), all.last())
        vm.onEvent(CreateRequestEvent.OnTableFieldClick)
        vm.onEvent(CreateRequestEvent.OnTablePicked("a"))
        vm.onEvent(CreateRequestEvent.OnTablePicked("b"))
        assertThat(vm.state.value.tables.size).isEqualTo(2)
        assertThat(vm.state.value.tables.first().reservations).isEqualTo(listOf(first, next))
        assertThat(vm.state.value.tableIds).isEqualTo(setOf("b"))

        tableRepository.tables = listOf(all.last().copy(reservations = listOf(first.copy(tableId = "b"))))
        vm.onEvent(CreateRequestEvent.OnTableFieldClick)
        vm.onEvent(CreateRequestEvent.OnTablePicked("b"))
        assertThat(vm.state.value.tables.single().id).isEqualTo("b")
        assertThat(vm.state.value.tableIds).isEmpty()
        assertThat(vm.state.value.selectionChanged).isEqualTo(true)
    }

    private fun createViewModel(
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
    ) = CreateRequestViewModel(
        savedStateHandle = savedStateHandle,
        router = router,
        gameRepository = gameRepository,
        gameEventRepository = gameEventRepository,
        tableRepository = tableRepository,
    )
}
