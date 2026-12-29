package ru.gohasoft.wanderingtable.feature.main.settings

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.gohasoft.wanderingtable.domain.notification.model.NotificationSettings
import ru.gohasoft.wanderingtable.domain.notification.push.NotificationChannelProvider
import ru.gohasoft.wanderingtable.domain.notification.push.NotificationChannelSettings
import ru.gohasoft.wanderingtable.domain.notification.push.NotificationChannelStatus
import ru.gohasoft.wanderingtable.feature.main.fake.FakeGameRepository
import ru.gohasoft.wanderingtable.feature.main.fake.FakeNotificationSettingsRepository
import ru.gohasoft.wanderingtable.feature.main.fake.FakeRouter
import ru.gohasoft.wanderingtable.feature.main.fake.TestGameEvents
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsEffect
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsEvent
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsViewModel

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationSettingsViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var router: FakeRouter
    private lateinit var settingsRepository: FakeNotificationSettingsRepository
    private lateinit var gameRepository: FakeGameRepository
    private lateinit var channelProvider: FakeChannelProvider

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        router = FakeRouter()
        settingsRepository = FakeNotificationSettingsRepository()
        channelProvider = FakeChannelProvider()
        gameRepository = FakeGameRepository().apply {
            games = listOf(
                TestGameEvents.game(id = "g1", name = "Catan"),
                TestGameEvents.game(id = "g2", name = "Chess"),
            )
        }
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `channel toggles wait for Android and skipping preserves their status`() = runTest {
        val viewModel = createViewModel()
        viewModel.onEvent(NotificationSettingsEvent.OnClubNewsChanged(false))

        assertThat(viewModel.state.value.clubNews).isTrue()
        assertThat(settingsRepository.settings.value.clubNews).isTrue()
        assertThat(viewModel.state.value.channelSettingsDialog?.enable).isEqualTo(false)

        viewModel.onEvent(NotificationSettingsEvent.OnChannelSettingsDismissed)
        assertThat(viewModel.state.value.channelSettingsDialog).isNull()
        assertThat(viewModel.state.value.clubNews).isTrue()
    }

    @Test
    fun `confirming a channel dialog opens that channel and refresh reflects Android`() = runTest {
        val viewModel = createViewModel()
        viewModel.effects.test {
            viewModel.onEvent(NotificationSettingsEvent.OnGameInvitesChanged(false))
            viewModel.onEvent(NotificationSettingsEvent.OnChannelSettingsConfirmed)
            assertThat(awaitItem()).isEqualTo(
                NotificationSettingsEffect.OpenChannelSettings("opponents"),
            )
        }
        channelProvider.opponentsEnabled = false
        viewModel.onEvent(NotificationSettingsEvent.OnSystemSettingsChanged)
        assertThat(viewModel.state.value.gameInvites).isFalse()
        assertThat(viewModel.state.value.clubNews).isTrue()
        assertThat(viewModel.state.value.channelSettingsDialog).isNull()
    }

    @Test
    fun `channel state follows Android even when legacy local flags are disabled`() = runTest {
        settingsRepository.settings.value = NotificationSettings(
            clubNews = false,
            gameReminders = false,
            opponentsMatch = false,
            watchedGameIds = setOf("g1"),
            mutedGameIds = setOf("g1"),
        )
        val viewModel = createViewModel()
        assertThat(viewModel.state.value.clubNews).isTrue()
        assertThat(viewModel.state.value.gameReminders).isTrue()
        assertThat(viewModel.state.value.gameInvites).isTrue()
    }

    @Test
    fun `push change checks permission history and denial opens the settings alert`() = runTest {
        channelProvider.notificationsEnabled = false
        val viewModel = createViewModel()
        viewModel.effects.test {
            viewModel.onEvent(NotificationSettingsEvent.OnPushEnabledChanged(true))
            assertThat(awaitItem()).isEqualTo(NotificationSettingsEffect.CheckPermissionHistory)
            viewModel.onEvent(NotificationSettingsEvent.OnPermissionHistoryReceived(true))
            assertThat(viewModel.state.value.isPermissionSettingsDialogVisible).isTrue()
            viewModel.onEvent(NotificationSettingsEvent.OnPermissionSettingsConfirmed)
            assertThat(awaitItem()).isEqualTo(NotificationSettingsEffect.OpenSystemSettings)
        }
    }

    @Test
    fun `first push enable requests permission and follows Android`() = runTest {
        channelProvider.notificationsEnabled = false
        val viewModel = createViewModel()
        viewModel.effects.test {
            viewModel.onEvent(NotificationSettingsEvent.OnPushEnabledChanged(true))
            assertThat(awaitItem()).isEqualTo(NotificationSettingsEffect.CheckPermissionHistory)
            viewModel.onEvent(NotificationSettingsEvent.OnPermissionHistoryReceived(false))
            assertThat(awaitItem()).isEqualTo(NotificationSettingsEffect.RequestPermission)
        }
        viewModel.onEvent(NotificationSettingsEvent.OnPermissionResult(false))
        assertThat(viewModel.state.value.canPostNotifications).isFalse()
        channelProvider.notificationsEnabled = true
        viewModel.onEvent(NotificationSettingsEvent.OnAppSettingsReturned(true))
        assertThat(viewModel.state.value.canPostNotifications).isTrue()
    }

    @Test
    fun `a watched game moves from picker to list and gets a channel`() = runTest {
        val viewModel = createViewModel()
        viewModel.onEvent(NotificationSettingsEvent.OnGamePicked("g1"))
        assertThat(viewModel.state.value.watchedGames.map { it.name }).containsExactly("Catan")
        assertThat(viewModel.state.value.pickableGames.map { it.name }).containsExactly("Chess")
        assertThat(viewModel.state.value.isGamePickerVisible).isFalse()
        assertThat(channelProvider.watchedGames).isEqualTo(mapOf("g1" to "Catan"))
    }

    @Test
    fun blockedGameCanBeAddedAfterEnablingChannel() = runTest {
        val viewModel = createViewModel()
        viewModel.onEvent(NotificationSettingsEvent.OnGamePicked("g1"))
        channelProvider.blockedGames = setOf("g1")
        viewModel.onEvent(NotificationSettingsEvent.OnSystemSettingsChanged)
        assertThat(viewModel.state.value.watchedGames).isEmpty()
        assertThat(settingsRepository.settings.value.watchedGameIds).isEmpty()
        viewModel.onEvent(NotificationSettingsEvent.OnGamePicked("g1"))
        assertThat(viewModel.state.value.channelSettingsDialog?.enable).isEqualTo(true)
        viewModel.onEvent(NotificationSettingsEvent.OnChannelSettingsConfirmed)
        channelProvider.blockedGames = emptySet()
        viewModel.onEvent(NotificationSettingsEvent.OnChannelSettingsReturned)
        assertThat(settingsRepository.settings.value.watchedGameIds).isEqualTo(setOf("g1"))
    }

    @Test
    fun blockedAppShowsAllChannelsOffAndRoutesToAppSettings() = runTest {
        channelProvider.notificationsEnabled = false
        channelProvider.opponentsEnabled = false
        settingsRepository.settings.value = NotificationSettings(watchedGameIds = setOf("g1"))
        val viewModel = createViewModel()
        with(viewModel.state.value) {
            assertThat(canPostNotifications).isFalse()
            assertThat(gameInvites).isFalse()
            assertThat(clubNews).isFalse()
            assertThat(gameReminders).isFalse()
            assertThat(watchedGames.map { it.id }).containsExactly("g1")
        }
        viewModel.effects.test {
            listOf(
                NotificationSettingsEvent.OnGameInvitesChanged(true),
                NotificationSettingsEvent.OnClubNewsChanged(true),
                NotificationSettingsEvent.OnGameRemindersChanged(true),
                NotificationSettingsEvent.OnWatchedGameChanged("g1", true),
            ).forEach { event ->
                viewModel.onEvent(event)
                assertThat(viewModel.state.value.channelSettingsDialog).isNull()
                assertThat(viewModel.state.value.isPermissionSettingsDialogVisible).isTrue()
                viewModel.onEvent(NotificationSettingsEvent.OnPermissionSettingsConfirmed)
                assertThat(awaitItem()).isEqualTo(NotificationSettingsEffect.OpenSystemSettings)
            }
        }
        channelProvider.notificationsEnabled = true
        viewModel.onEvent(NotificationSettingsEvent.OnSystemSettingsChanged)
        with(viewModel.state.value) {
            assertThat(gameInvites).isFalse()
            assertThat(clubNews).isTrue()
            assertThat(gameReminders).isTrue()
            assertThat(watchedGames.map { it.id }).containsExactly("g1")
        }
    }

    @Test
    fun pushOffWaitsForAndroid() = runTest {
        val viewModel = createViewModel()
        viewModel.effects.test {
            viewModel.onEvent(NotificationSettingsEvent.OnPushEnabledChanged(false))
            assertThat(viewModel.state.value.isPermissionSettingsDialogVisible).isTrue()
            viewModel.onEvent(NotificationSettingsEvent.OnPermissionSettingsDismissed)
            assertThat(viewModel.state.value.isPermissionSettingsDialogVisible).isFalse()
            assertThat(viewModel.state.value.canPostNotifications).isTrue()
            expectNoEvents()

            viewModel.onEvent(NotificationSettingsEvent.OnPushEnabledChanged(false))
            expectNoEvents()
            viewModel.onEvent(NotificationSettingsEvent.OnPermissionSettingsConfirmed)
            assertThat(awaitItem()).isEqualTo(NotificationSettingsEffect.OpenSystemSettings)
            assertThat(viewModel.state.value.canPostNotifications).isTrue()
            channelProvider.notificationsEnabled = false
            viewModel.onEvent(NotificationSettingsEvent.OnAppSettingsReturned(false))
            assertThat(viewModel.state.value.canPostNotifications).isFalse()
        }
    }

    private fun createViewModel() = NotificationSettingsViewModel(
        router = router,
        settingsRepository = settingsRepository,
        gameRepository = gameRepository,
        channelProvider = channelProvider,
    )

    private class FakeChannelProvider : NotificationChannelProvider {
        var notificationsEnabled = true
        var opponentsEnabled = true
        var blockedGames = emptySet<String>()
        var watchedGames = emptyMap<String, String>()

        override fun getSettings(watchedGames: Map<String, String>): NotificationChannelSettings {
            this.watchedGames = watchedGames
            return NotificationChannelSettings(
                notificationsEnabled = notificationsEnabled,
                clubNews = NotificationChannelStatus("news", "Club news", true),
                gameReminders = NotificationChannelStatus("reminders", "Game reminders", true),
                opponents = NotificationChannelStatus("opponents", "Opponent matches", opponentsEnabled),
                games = watchedGames.mapValues { (id, name) ->
                    NotificationChannelStatus("game_$id", name, id !in blockedGames)
                },
            )
        }
    }
}
