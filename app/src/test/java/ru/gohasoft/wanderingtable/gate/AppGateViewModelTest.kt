package ru.gohasoft.wanderingtable.gate

import androidx.lifecycle.SavedStateHandle
import assertk.assertThat
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.exception.UnknownException
import ru.gohasoft.wanderingtable.core.domain.model.Session
import ru.gohasoft.wanderingtable.core.domain.model.notification.NotificationOpenRequest
import ru.gohasoft.wanderingtable.core.domain.model.notification.NotificationTarget
import ru.gohasoft.wanderingtable.core.domain.model.user.User
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.NewRoot
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.OpenLastExistingScreen
import ru.gohasoft.wanderingtable.gate.fake.FakeAppEntryScreens
import ru.gohasoft.wanderingtable.gate.fake.FakeAuthRepository
import ru.gohasoft.wanderingtable.gate.fake.FakeNotificationRepository
import ru.gohasoft.wanderingtable.gate.fake.FakeRouter

@OptIn(ExperimentalCoroutinesApi::class)
class AppGateViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var auth: FakeAuthRepository
    private lateinit var entries: FakeAppEntryScreens
    private lateinit var router: FakeRouter
    private lateinit var notifications: FakeNotificationRepository

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        auth = FakeAuthRepository()
        entries = FakeAppEntryScreens()
        router = FakeRouter()
        notifications = FakeNotificationRepository()
    }

    @AfterEach
    fun tearDown() { Dispatchers.resetMain() }

    private fun signIn() {
        auth.getSessionResult = Result.Success(Session(User(id = "1", name = "", email = "player@example.com")))
    }

    private fun model(saved: SavedStateHandle = SavedStateHandle()) =
        AppGateViewModel(auth, entries, saved, router, notifications)

    private fun request(id: String = "tap1", target: NotificationTarget? = NotificationTarget.News("n1")) =
        NotificationOpenRequest(id, "push-$id", target)

    @Test
    fun `existing session resolves to home`() = runTest {
        signIn()
        assertThat(model().startDestination.value).isEqualTo(entries.home())
    }

    @Test
    fun `no session resolves to login`() = runTest {
        assertThat(model().startDestination.value).isEqualTo(entries.login())
    }

    @Test
    fun `bootstrap failure resolves to login`() = runTest {
        auth.getSessionResult = Result.Error(UnknownException())
        assertThat(model().startDestination.value).isEqualTo(entries.login())
    }

    @Test
    fun `cold notification waits for the home stack and is marked read after opening`() = runTest {
        signIn()
        val vm = model()
        val tap = request()
        vm.onNotificationTapped(tap)
        assertThat(router.executedCommands).isEmpty()
        vm.onNavigationChanged(entries.home())
        val command = router.executedCommands.single() as OpenLastExistingScreen
        assertThat(command.screen).isEqualTo(entries.notificationDetails(tap.target!!))
        assertThat(notifications.markedAsRead).isEmpty()
        vm.onNavigationChanged(entries.home(), command.screen)
        assertThat(notifications.markedAsRead).isEqualTo(listOf(tap.notificationId))
    }

    @Test
    fun `login session emission cannot open a detail before auth replaces its root`() = runTest {
        val vm = model()
        val tap = request(target = NotificationTarget.Event("e1"))
        vm.onNotificationTapped(tap)
        vm.onNavigationChanged(entries.login())
        signIn()
        assertThat(router.executedCommands).isEmpty()
        vm.onNavigationChanged(entries.home())
        assertThat((router.executedCommands.single() as OpenLastExistingScreen).screen)
            .isEqualTo(entries.notificationDetails(tap.target!!))
    }

    @Test
    fun `warm notifications open their own destinations`() = runTest {
        signIn()
        val vm = model()
        vm.onNavigationChanged(entries.home())
        for (target in listOf(NotificationTarget.News("n1"), NotificationTarget.Event("e2"))) {
            val tap = request(target.toString(), target)
            vm.onNotificationTapped(tap)
            val command = router.executedCommands.last() as OpenLastExistingScreen
            assertThat(command.screen).isEqualTo(entries.notificationDetails(target))
            vm.onNavigationChanged(entries.home(), command.screen)
        }
        assertThat(router.executedCommands.size).isEqualTo(2)
        assertThat(notifications.markedAsRead.size).isEqualTo(2)
    }

    @Test
    fun `another push for the open event reuses the detail and marks that push read`() = runTest {
        signIn()
        val vm = model()
        val target = NotificationTarget.Event("e1")
        val destination = entries.notificationDetails(target)
        vm.onNavigationChanged(entries.home(), destination)
        vm.onNotificationTapped(request("join", target))
        vm.onNotificationTapped(request("reminder", target))
        assertThat(router.executedCommands).isEmpty()
        assertThat(notifications.markedAsRead).isEqualTo(listOf("push-join", "push-reminder"))
    }

    @Test
    fun `pending request survives process restoration before its navigation is applied`() = runTest {
        signIn()
        val saved = SavedStateHandle()
        val tap = request()
        val first = model(saved)
        first.onNotificationTapped(tap)
        first.onNavigationChanged(entries.home())
        val snapshot = saved.keys().associateWith { saved.get<Any?>(it) }
        router.executedCommands.clear()

        val restored = model(SavedStateHandle(snapshot))
        restored.onNotificationTapped(tap)
        restored.onNavigationChanged(entries.home())
        assertThat((router.executedCommands.single() as OpenLastExistingScreen).screen)
            .isEqualTo(entries.notificationDetails(tap.target!!))
    }

    @Test
    fun `handled intent replay after restoration does not reopen the detail`() = runTest {
        signIn()
        val saved = SavedStateHandle()
        val tap = request()
        val first = model(saved)
        first.onNotificationTapped(tap)
        first.onNavigationChanged(entries.home())
        val destination = (router.executedCommands.single() as OpenLastExistingScreen).screen
        first.onNavigationChanged(entries.home(), destination)
        val snapshot = saved.keys().associateWith { saved.get<Any?>(it) }
        router.executedCommands.clear()

        val restored = model(SavedStateHandle(snapshot))
        restored.onNotificationTapped(tap)
        restored.onNavigationChanged(entries.home(), destination)
        assertThat(router.executedCommands).isEmpty()
    }

    @Test
    fun `tap without destination only opens app and marks legacy notification read`() = runTest {
        signIn()
        val vm = model()
        vm.onNotificationTapped(request(target = null))
        vm.onNavigationChanged(entries.home())
        assertThat(router.executedCommands).isEmpty()
        assertThat(notifications.markedAsRead).isEqualTo(listOf("push-tap1"))
    }

    @Test
    fun `tap after session expiry requests login and preserves its target`() = runTest {
        signIn()
        val vm = model()
        vm.onNavigationChanged(entries.home())
        auth.getSessionResult = Result.Success(null)
        vm.onNotificationTapped(request())
        assertThat(router.executedCommands.single()).isInstanceOf<NewRoot>()
        vm.onNavigationChanged(entries.login())
        signIn()
        vm.onNavigationChanged(entries.home())
        assertThat(router.executedCommands.last()).isInstanceOf<OpenLastExistingScreen>()
    }
}
