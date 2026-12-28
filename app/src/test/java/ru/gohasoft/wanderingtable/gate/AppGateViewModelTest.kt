package ru.gohasoft.wanderingtable.gate

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CompletableDeferred
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.ShowSnackbar
import ru.gohasoft.wanderingtable.core.presentation.navigation.deeplink.DeepLinkHandler
import ru.gohasoft.wanderingtable.core.presentation.navigation.deeplink.DeepLinkResult
import ru.gohasoft.wanderingtable.core.presentation.navigation.deeplink.DeepLinkState
import ru.gohasoft.wanderingtable.deeplink.DefaultDeepLinkManager
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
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
import ru.gohasoft.wanderingtable.core.deeplink.DeepLink
import ru.gohasoft.wanderingtable.core.domain.model.user.User
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.BackTo
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.NewRoot
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.context.nav3.Navigation3CommandContext
import ru.gohasoft.wanderingtable.core.presentation.navigation.screen.compose.ComposableScreen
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

    private val openDetail = DeepLinkHandler<DeepLink> {
        val command = entries.notificationDetails(it)
        DeepLinkResult.Execute(command, arrived = command::matches)
    }

    private fun manager(handler: DeepLinkHandler<DeepLink> = openDetail) =
        DefaultDeepLinkManager(
            router, mapOf(DeepLink.News::class.java to handler, DeepLink.Event::class.java to handler)
        )

    private fun model(saved: SavedStateHandle = SavedStateHandle(), links: DefaultDeepLinkManager = manager()) =
        AppGateViewModel(auth, entries, saved, router, notifications, links)

    @Test
    fun `new request cancels suspended work and only the latest source is acknowledged`() = runTest {
        signIn()
        val block = CompletableDeferred<Unit>()
        val links = manager(DeepLinkHandler { link ->
            if (link is DeepLink.News) block.await()
            DeepLinkResult.Completed
        })
        val vm = model(links = links)
        vm.onNavigationChanged(entries.home())
        vm.onNotificationTapped(request("first"))
        assertThat(links.state.value).isEqualTo(DeepLinkState.PROCESSING)
        links.open(request("second", DeepLink.Event("e1")))
        block.complete(Unit)
        assertThat(notifications.markedAsRead).isEqualTo(listOf("push-second"))
        assertThat(links.state.value).isEqualTo(DeepLinkState.IDLE)
        assertThat(router.executedCommands).isEmpty()
    }

    @Test
    fun `failed handler shows an error without acknowledging the notification`() = runTest {
        signIn()
        val links = manager(DeepLinkHandler { DeepLinkResult.Failed(UnknownException()) })
        val vm = model(links = links)
        vm.onNavigationChanged(entries.home())
        links.open(request())
        assertThat(router.executedCommands.single()).isInstanceOf<ShowSnackbar>()
        assertThat(notifications.markedAsRead).isEmpty()
        assertThat(links.state.value).isEqualTo(DeepLinkState.IDLE)
    }

    @Test
    fun `direct link waits for login without notification side effects`() = runTest {
        val links = manager()
        val vm = model(links = links)
        vm.onNavigationChanged(entries.login())
        links.open(DeepLink.News("1"))
        assertThat(links.state.value).isEqualTo(DeepLinkState.WAITING_FOR_SESSION)
        signIn()
        assertThat(router.executedCommands).isEmpty()
        vm.onNavigationChanged(entries.home())
        val destination = applyNavigation(router.executedCommands.single() as BackTo)
        vm.onNavigationChanged(entries.home(), destination)
        assertThat(links.state.value).isEqualTo(DeepLinkState.IDLE)
        assertThat(notifications.markedAsRead).isEmpty()
    }

    @Test
    fun `compound fallback always executes even when already on home`() = runTest {
        signIn()
        val links = manager(DeepLinkHandler {
            DeepLinkResult.Execute(NewRoot(entries.home()), { }, arrived = { it == entries.home() })
        })
        val vm = model(links = links)
        vm.onNavigationChanged(entries.home())
        links.open(request())
        assertThat(router.executedCommands.size).isEqualTo(2)
        assertThat(notifications.markedAsRead).isEqualTo(listOf("push-tap1"))
    }

    @Test
    fun `expired session cancels loading before navigation and retries after login`() = runTest {
        signIn()
        val block = CompletableDeferred<Unit>()
        val links = manager(DeepLinkHandler { link ->
            block.await()
            openDetail.handle(link)
        })
        val vm = model(links = links)
        vm.onNavigationChanged(entries.home())
        vm.onNotificationTapped(request())
        auth.getSessionResult = Result.Success(null)
        vm.onNavigationChanged(entries.login())
        block.complete(Unit)
        assertThat(router.executedCommands.single()).isInstanceOf<NewRoot>()
        assertThat(notifications.markedAsRead).isEmpty()
        signIn()
        vm.onNavigationChanged(entries.home())
        assertThat(router.executedCommands.last()).isInstanceOf<BackTo>()
    }

    private fun request(id: String = "tap1", target: DeepLink? = DeepLink.News("n1")) =
        NotificationOpenRequest(id, "push-$id", target)

    private suspend fun applyNavigation(command: BackTo): ComposableScreen {
        val stack = NavBackStack<NavKey>(entries.home())
        command.execute(Navigation3CommandContext(stack) { error("Unexpected snackbar") })
        return stack.last() as ComposableScreen
    }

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
        val destination = applyNavigation(router.executedCommands.single() as BackTo)
        assertThat(destination).isEqualTo(entries.detailScreen(tap.deepLink!!))
        assertThat(notifications.markedAsRead).isEmpty()
        vm.onNavigationChanged(entries.home(), destination)
        assertThat(notifications.markedAsRead).isEqualTo(listOf(tap.notificationId))
    }

    @Test
    fun `login session emission cannot open a detail before auth replaces its root`() = runTest {
        val vm = model()
        val tap = request(target = DeepLink.Event("e1"))
        vm.onNotificationTapped(tap)
        vm.onNavigationChanged(entries.login())
        signIn()
        assertThat(router.executedCommands).isEmpty()
        vm.onNavigationChanged(entries.home())
        assertThat(applyNavigation(router.executedCommands.single() as BackTo))
            .isEqualTo(entries.detailScreen(tap.deepLink!!))
    }

    @Test
    fun `warm notifications open their own destinations`() = runTest {
        signIn()
        val vm = model()
        vm.onNavigationChanged(entries.home())
        for (target in listOf(DeepLink.News("n1"), DeepLink.Event("e2"))) {
            val tap = request(target.toString(), target)
            vm.onNotificationTapped(tap)
            val destination = applyNavigation(router.executedCommands.last() as BackTo)
            assertThat(destination).isEqualTo(entries.detailScreen(target))
            vm.onNavigationChanged(entries.home(), destination)
        }
        assertThat(router.executedCommands.size).isEqualTo(2)
        assertThat(notifications.markedAsRead.size).isEqualTo(2)
    }

    @Test
    fun `another push for the open event reuses the detail and marks that push read`() = runTest {
        signIn()
        val vm = model()
        val target = DeepLink.Event("e1")
        val destination = entries.detailScreen(target)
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
        assertThat(applyNavigation(router.executedCommands.single() as BackTo))
            .isEqualTo(entries.detailScreen(tap.deepLink!!))
    }

    @Test
    fun `handled intent replay after restoration does not reopen the detail`() = runTest {
        signIn()
        val saved = SavedStateHandle()
        val tap = request()
        val first = model(saved)
        first.onNotificationTapped(tap)
        first.onNavigationChanged(entries.home())
        val destination = applyNavigation(router.executedCommands.single() as BackTo)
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
        assertThat(router.executedCommands.last()).isInstanceOf<BackTo>()
    }

    @Test
    fun `another news id does not acknowledge the pending push or dispatch twice`() = runTest {
        signIn()
        val vm = model()
        val other = entries.detailScreen(DeepLink.News("n2"))
        vm.onNavigationChanged(entries.home(), other)
        vm.onNotificationTapped(request())
        vm.onNavigationChanged(entries.home(), other)
        assertThat(notifications.markedAsRead).isEmpty()
        val destination = applyNavigation(router.executedCommands.single() as BackTo)
        vm.onNavigationChanged(entries.home(), destination)
        assertThat(notifications.markedAsRead).isEqualTo(listOf("push-tap1"))
    }
}
