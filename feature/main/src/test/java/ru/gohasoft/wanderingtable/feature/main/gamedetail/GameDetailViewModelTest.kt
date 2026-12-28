package ru.gohasoft.wanderingtable.feature.main.gamedetail

import assertk.assertThat
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource.StringResource
import ru.gohasoft.wanderingtable.feature.main.R
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import kotlinx.coroutines.Dispatchers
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
import ru.gohasoft.wanderingtable.core.domain.model.Session
import ru.gohasoft.wanderingtable.core.domain.model.event.GameEventStatus
import ru.gohasoft.wanderingtable.core.domain.model.event.PlayerOutcome
import ru.gohasoft.wanderingtable.core.domain.model.event.PlayerResult
import ru.gohasoft.wanderingtable.core.domain.model.game.GameResultType
import ru.gohasoft.wanderingtable.core.domain.model.user.Role
import ru.gohasoft.wanderingtable.core.domain.model.user.User
import ru.gohasoft.wanderingtable.feature.main.deeplink.EventLinkDetails
import ru.gohasoft.wanderingtable.feature.main.fake.FakeAuthRepository
import ru.gohasoft.wanderingtable.feature.main.fake.FakeGameEventRepository
import ru.gohasoft.wanderingtable.feature.main.fake.FakeGameRepository
import ru.gohasoft.wanderingtable.feature.main.fake.FakeRouter
import ru.gohasoft.wanderingtable.feature.main.fake.TestGameEvents
import ru.gohasoft.wanderingtable.feature.main.screen.gamedetail.GameDetailScreen
import ru.gohasoft.wanderingtable.feature.main.screen.gamedetail.GameDetailViewModel
import ru.gohasoft.wanderingtable.feature.main.screen.gamedetail.GameDetailAction
import ru.gohasoft.wanderingtable.feature.main.screen.gamedetail.GameDetailEvent
import ru.gohasoft.wanderingtable.core.domain.model.event.EventMember
import ru.gohasoft.wanderingtable.core.domain.model.event.GameEventType
import assertk.assertions.isNull

class GameDetailViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var router: FakeRouter
    private lateinit var authRepository: FakeAuthRepository
    private lateinit var gameRepository: FakeGameRepository
    private lateinit var gameEventRepository: FakeGameEventRepository

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        router = FakeRouter()
        authRepository = FakeAuthRepository().apply {
            getSessionResult = Result.Success(
                Session(User(id = ME, name = "Me", email = "me@example.com"))
            )
        }
        gameRepository = FakeGameRepository().apply { games = listOf(TestGameEvents.game()) }
        gameEventRepository = FakeGameEventRepository()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the creator is offered cancel, never leave`() = runTest {
        gameEventRepository.getEventResult = Result.Success(
            TestGameEvents.event(creatorId = ME, participants = listOf(ME))
        )

        val viewModel = createViewModel()

        assertThat(viewModel.state.value.action).isEqualTo(GameDetailAction.CANCEL)
    }

    @Test
    fun `a participant who is not the creator is offered leave`() = runTest {
        gameEventRepository.getEventResult = Result.Success(
            TestGameEvents.event(participants = listOf("host", ME), participantsCount = 2)
        )

        val viewModel = createViewModel()

        assertThat(viewModel.state.value.action).isEqualTo(GameDetailAction.LEAVE)
    }

    @Test
    fun `an outsider is offered join while seats remain`() = runTest {
        gameEventRepository.getEventResult = Result.Success(
            TestGameEvents.event(participants = listOf("host"))
        )

        val viewModel = createViewModel()

        assertThat(viewModel.state.value.action).isEqualTo(GameDetailAction.JOIN)
    }

    @Test
    fun `a full game offers nothing`() = runTest {
        gameEventRepository.getEventResult = Result.Success(
            TestGameEvents.event(
                participants = listOf("host", "other"),
                participantsCount = 2,
                maxParticipants = 2,
            )
        )

        val viewModel = createViewModel()

        assertThat(viewModel.state.value.action).isEqualTo(GameDetailAction.NONE)
    }

    @Test
    fun `a finished game offers nothing even to its creator`() = runTest {
        gameEventRepository.getEventResult = Result.Success(
            TestGameEvents.event(
                creatorId = ME,
                status = GameEventStatus.FINISHED,
                participants = listOf(ME),
            )
        )

        val viewModel = createViewModel()

        assertThat(viewModel.state.value.action).isEqualTo(GameDetailAction.NONE)
    }

    @Test
    fun `a 409 on join clears the in-flight flag and keeps the screen loaded`() = runTest {
        gameEventRepository.getEventResult = Result.Success(
            TestGameEvents.event(participants = listOf("host"))
        )
        gameEventRepository.joinResult = Result.Error(NetworkException.Conflict())

        val viewModel = createViewModel()
        viewModel.onEvent(GameDetailEvent.OnPrimaryActionClick)

        assertThat(gameEventRepository.joinCallCount).isEqualTo(1)
        assertThat(viewModel.state.value.isActionInProgress).isEqualTo(false)
        assertThat(viewModel.state.value.title).isEqualTo("Settlers of Catan")
    }

    @Test
    fun `leaving calls leave, not cancel`() = runTest {
        gameEventRepository.getEventResult = Result.Success(
            TestGameEvents.event(participants = listOf("host", ME), participantsCount = 2)
        )

        val viewModel = createViewModel()
        viewModel.onEvent(GameDetailEvent.OnPrimaryActionClick)

        assertThat(gameEventRepository.leaveCallCount).isEqualTo(1)
        assertThat(gameEventRepository.cancelCallCount).isEqualTo(0)
    }

    @Test
    fun `a missing event shows an error instead of an empty screen`() = runTest {
        gameEventRepository.getEventResult = Result.Error(NetworkException.NotFound())

        val viewModel = createViewModel()

        assertThat(viewModel.state.value.error).isNotNull()
        assertThat(viewModel.state.value.isLoaded).isEqualTo(false)
    }

    @Test
    fun `competition detail keeps the event title and omits a missing start time`() = runTest {
        for (type in listOf(GameEventType.SINGLE_TOURNAMENT, GameEventType.CHAMPIONSHIP, GameEventType.LEAGUE)) {
            gameEventRepository.getEventResult = Result.Success(
                TestGameEvents.event(type = type, startsAt = null).copy(title = "Club competition"),
            )
            val state = createViewModel().state.value
            assertThat(state.title).isEqualTo("Club competition")
            assertThat(state.isCompetition).isEqualTo(true)
            assertThat(state.dateTimeLabel).isNull()
            assertThat(state.skillLabel).isNull()
            assertThat(state.eventTypeLabel).isNotNull()
        }
    }

    @Test
    fun `detail uses roster order and game specific win rates`() = runTest {
        val event = TestGameEvents.event(
            creatorId = "host",
            participantsCount = 2,
            participants = listOf("host", ME),
        ).copy(
            tableNumber = 3,
            members = listOf(
                EventMember(ME, "Sam", wins = 5, gameWins = 0, gamePlays = 0),
                EventMember("host", "Alex Lee", wins = 20, gameWins = 2, gamePlays = 3),
            ),
        )
        gameEventRepository.getEventResult = Result.Success(event)

        val state = createViewModel().state.value

        assertThat(state.hostInitials).isEqualTo("AL")
        assertThat(state.tableNumber).isEqualTo(3)
        assertThat(state.players.first().winRateLabel)
            .isEqualTo(StringResource(R.string.game_detail_win_rate, listOf("67")))
        assertThat(state.players.last().winRateLabel).isEqualTo(StringResource(R.string.game_detail_no_plays))
        assertThat(state.players.last().initials).isEqualTo("S")
    }

    @Test
    fun `photos arrive independently without blocking the roster or failing the screen`() = runTest {
        val hostPhoto = MutableStateFlow<Result<ByteArray>>(Result.Loading())
        val guestPhoto = byteArrayOf(1, 2, 3)
        gameEventRepository.avatars["host"] = hostPhoto
        gameEventRepository.avatars[ME] = flowOf(Result.Error(NetworkException.NoInternet()))
        gameEventRepository.avatars["guest"] = flowOf(Result.Success(guestPhoto))
        gameEventRepository.getEventResult = Result.Success(
            TestGameEvents.event(creatorId = "host", participants = listOf("host", ME, "guest", "other")).copy(
                members = listOf(
                    EventMember("host", "Alex Lee", 0, 0, 0, hasAvatar = true),
                    EventMember(ME, "Sam", 0, 0, 0, hasAvatar = true),
                    EventMember("other", "Bob", 0, 0, 0),
                    EventMember("guest", "Tina", 0, 0, 0, hasAvatar = true),
                ),
            )
        )
        val vm = createViewModel()
        val waiting = vm.state.value
        assertThat(waiting.isBusy).isEqualTo(false)
        assertThat(waiting.hostInitials).isEqualTo("AL")
        assertThat(waiting.players.map { it.initials }).isEqualTo(listOf("AL", "S", "T", "B"))
        assertThat(waiting.avatars.keys).isEqualTo(setOf("guest"))
        assertThat(waiting.avatars["guest"]).isEqualTo(guestPhoto)
        assertThat(waiting.error).isNull()
        assertThat(router.executedCommands.size).isEqualTo(0)
        assertThat(gameEventRepository.avatarRequests)
            .isEqualTo(listOf("e1" to "host", "e1" to ME, "e1" to "guest"))

        val jpeg = byteArrayOf(4, 5)
        hostPhoto.value = Result.Success(jpeg)
        val loaded = vm.state.value
        assertThat(loaded.avatars[loaded.hostId]).isEqualTo(jpeg)
        assertThat(loaded.avatars[loaded.players.first().id]).isEqualTo(jpeg)
        assertThat(loaded.avatars[ME]).isNull()
    }

    @Test
    fun `refresh discards old photos and ignores a late download for a departed player`() = runTest {
        val pending = MutableStateFlow<Result<ByteArray>>(Result.Loading())
        val host = EventMember("host", "Host", 0, 0, 0, hasAvatar = true)
        val event = TestGameEvents.event(creatorId = "host", participants = listOf(ME)).copy(
            members = listOf(host, EventMember(ME, "Sam", 0, 0, 0, hasAvatar = true)),
        )
        gameEventRepository.getEventResult = Result.Success(event)
        gameEventRepository.avatars["host"] = flowOf(Result.Success(byteArrayOf(1)))
        gameEventRepository.avatars[ME] = pending
        val vm = createViewModel()
        assertThat(vm.state.value.avatars.keys).isEqualTo(setOf("host"))
        gameEventRepository.getEventResult = Result.Success(
            event.copy(participants = emptyList(), members = listOf(host.copy(hasAvatar = false))),
        )
        vm.onEvent(GameDetailEvent.OnRefresh)
        pending.value = Result.Success(byteArrayOf(2))
        assertThat(vm.state.value.avatars.isEmpty()).isEqualTo(true)
        assertThat(vm.state.value.players.isEmpty()).isEqualTo(true)
    }

    @Test
    fun `pull refresh shows zero wins before the start and hides the rate after the game`() = runTest {
        val event = TestGameEvents.event(creatorId = ME, participants = listOf(ME))
        gameEventRepository.getEventResult = Result.Success(event)
        val vm = createViewModel()
        val full = event.copy(
            participants = listOf(ME, "guest"),
            participantsCount = 2,
            members = listOf(EventMember("guest", "Sam", wins = 3, gameWins = 0, gamePlays = 5)),
        )
        gameEventRepository.getEventResult = Result.Success(full)
        vm.onEvent(GameDetailEvent.OnRefresh)
        assertThat(vm.state.value.canStart).isEqualTo(true)
        assertThat(vm.state.value.players.last().winRateLabel)
            .isEqualTo(StringResource(R.string.game_detail_win_rate, listOf("0")))

        gameEventRepository.getEventResult = Result.Success(full.copy(status = GameEventStatus.FINISHED))
        vm.onEvent(GameDetailEvent.OnRefresh)
        assertThat(vm.state.value.players.last().winRateLabel).isNull()
        assertThat(vm.state.value.isRefreshing).isEqualTo(false)
    }

    @Test
    fun `failed pull refresh keeps the displayed roster`() = runTest {
        gameEventRepository.getEventResult = Result.Success(TestGameEvents.event(participants = listOf(ME)))
        val vm = createViewModel()
        val before = vm.state.value
        gameEventRepository.getEventResult = Result.Error(NetworkException.NoInternet())
        vm.onEvent(GameDetailEvent.OnRefresh)
        assertThat(vm.state.value).isEqualTo(before)
        assertThat(router.executedCommands.size).isEqualTo(1)
    }

    @Test
    fun `resuming an open detail reloads participants after a notification`() = runTest {
        gameEventRepository.getEventResult = Result.Success(TestGameEvents.event(participantsCount = 1))
        val viewModel = createViewModel()
        viewModel.onEvent(GameDetailEvent.OnResume)
        gameEventRepository.getEventResult = Result.Success(TestGameEvents.event(participantsCount = 2, participants = listOf("host", ME)))
        viewModel.onEvent(GameDetailEvent.OnResume)
        assertThat(viewModel.state.value.players.size).isEqualTo(2)
    }

    @Test
    fun `creator cannot start below minimum but can start exactly at it`() = runTest {
        val event = TestGameEvents.event(creatorId = ME, participantsCount = 1)
        gameEventRepository.getEventResult = Result.Success(event)
        val vm = createViewModel()
        assertThat(vm.state.value.missingPlayers).isEqualTo(1)
        assertThat(vm.state.value.canStart).isEqualTo(false)
        vm.onEvent(GameDetailEvent.OnStartClick)
        assertThat(gameEventRepository.starts).isEqualTo(0)

        gameEventRepository.getEventResult = Result.Success(event.copy(participantsCount = 2))
        vm.onEvent(GameDetailEvent.OnRetryClick)
        assertThat(vm.state.value.canStart).isEqualTo(true)
        vm.onEvent(GameDetailEvent.OnStartClick)
        assertThat(gameEventRepository.starts).isEqualTo(1)
    }

    @Test
    fun `only the host or manager can manage a regular play`() = runTest {
        gameEventRepository.getEventResult = Result.Success(TestGameEvents.event(participantsCount = 2))
        val guest = createViewModel()
        guest.onEvent(GameDetailEvent.OnStartClick)
        assertThat(gameEventRepository.starts).isEqualTo(0)
        authRepository.getSessionResult = Result.Success(
            Session(User(ME, "Manager", "manager@example.com", roles = listOf(Role.CLUB_MANAGER)))
        )
        assertThat(createViewModel().state.value.canStart).isEqualTo(true)
    }

    @Test
    fun `finish requires every player and sends only the game scoring format`() = runTest {
        gameEventRepository.getEventResult = Result.Success(
            TestGameEvents.event(
                creatorId = ME,
                status = GameEventStatus.IN_PROGRESS,
                participantsCount = 2,
                participants = listOf(ME, "guest"),
            )
        )
        for (type in GameResultType.entries) {
            gameRepository.games = listOf(TestGameEvents.game().copy(resultType = type))
            val vm = createViewModel()
            val (value, expected) = when (type) {
                GameResultType.POINTS -> "-2" to PlayerResult.Points(ME, -2)
                GameResultType.PLACEMENT -> "1" to PlayerResult.Placement(ME, 1)
                GameResultType.WIN_LOSS -> "WIN" to PlayerResult.Outcome(ME, PlayerOutcome.WIN)
            }
            vm.onEvent(GameDetailEvent.OnFinishClick)
            vm.onEvent(GameDetailEvent.OnResultChanged(ME, value))
            vm.onEvent(GameDetailEvent.OnSubmitResults)
            assertThat(gameEventRepository.submissions.size).isEqualTo(0)
            vm.onEvent(GameDetailEvent.OnRefresh)
            assertThat(vm.state.value.entries[ME]).isEqualTo(value)
            if (type == GameResultType.PLACEMENT) {
                vm.onEvent(GameDetailEvent.OnResultChanged("guest", "0"))
                assertThat(vm.state.value.results()).isNull()
            }
            vm.onEvent(GameDetailEvent.OnResultChanged("guest", if (type == GameResultType.WIN_LOSS) "LOSS" else "2"))
            vm.onEvent(GameDetailEvent.OnSubmitResults)
            val sent = gameEventRepository.submissions.single()
            assertThat(sent.first()).isEqualTo(expected)
            assertThat(sent.last().userId).isEqualTo("guest")
            gameEventRepository.submissions.clear()
        }
    }

    private val linkDetails = EventLinkDetails()

    @Test
    fun `prefetched roster is used once and later refresh goes online`() = runTest {
        linkDetails.offer(TestGameEvents.event(status = GameEventStatus.PLANNED))
        gameEventRepository.getEventResult = Result.Success(TestGameEvents.event(status = GameEventStatus.IN_PROGRESS))
        val vm = createViewModel()
        assertThat(vm.state.value.status).isEqualTo(GameEventStatus.PLANNED)
        assertThat(linkDetails.updates.value).isNull()
        vm.onEvent(GameDetailEvent.OnRefresh)
        assertThat(vm.state.value.status).isEqualTo(GameEventStatus.IN_PROGRESS)
    }

    private fun createViewModel() = GameDetailViewModel(
        screen = GameDetailScreen(eventId = "e1"),
        router = router,
        authRepository = authRepository,
        gameRepository = gameRepository,
        gameEventRepository = gameEventRepository,
        linkDetails = linkDetails,
    )

    private companion object {
        const val ME = "me"
    }
}
