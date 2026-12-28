package ru.gohasoft.wanderingtable.feature.main.notifications

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import assertk.assertThat
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isTrue
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import ru.gohasoft.wanderingtable.core.deeplink.DeepLink
import ru.gohasoft.wanderingtable.core.deeplink.DeepLinkRequest
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.exception.NetworkException
import ru.gohasoft.wanderingtable.core.domain.model.event.GameEventStatus
import ru.gohasoft.wanderingtable.core.domain.model.notification.Notification
import ru.gohasoft.wanderingtable.core.domain.model.notification.NotificationOpenRequest
import ru.gohasoft.wanderingtable.core.domain.model.notification.NotificationType
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.ShowSnackbar
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.context.nav3.Navigation3CommandContext
import ru.gohasoft.wanderingtable.core.presentation.navigation.deeplink.DeepLinkManager
import ru.gohasoft.wanderingtable.core.presentation.navigation.deeplink.DeepLinkResult
import ru.gohasoft.wanderingtable.core.presentation.navigation.deeplink.DeepLinkState
import ru.gohasoft.wanderingtable.feature.main.deeplink.EventDeepLinkHandler
import ru.gohasoft.wanderingtable.feature.main.deeplink.EventLinkDetails
import ru.gohasoft.wanderingtable.feature.main.deeplink.HomeTabRequests
import ru.gohasoft.wanderingtable.feature.main.deeplink.NewsDeepLinkHandler
import ru.gohasoft.wanderingtable.feature.main.fake.FakeGameEventRepository
import ru.gohasoft.wanderingtable.feature.main.fake.FakeNewsRepository
import ru.gohasoft.wanderingtable.feature.main.fake.FakeNotificationRepository
import ru.gohasoft.wanderingtable.feature.main.fake.FakeRouter
import ru.gohasoft.wanderingtable.feature.main.fake.TestGameEvents
import ru.gohasoft.wanderingtable.feature.main.screen.gamedetail.GameDetailScreen
import ru.gohasoft.wanderingtable.feature.main.screen.newsdetail.NewsDetailScreen
import ru.gohasoft.wanderingtable.feature.main.screen.notifications.NotificationsEvent
import ru.gohasoft.wanderingtable.feature.main.screen.notifications.NotificationsViewModel
import ru.gohasoft.wanderingtable.feature.main.screen.shell.MainShellScreen

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationNavigationTest {
    private val repository = FakeNotificationRepository()
    private val router = FakeRouter()
    private val home = HomeTabRequests()
    private val news = FakeNewsRepository()
    private val events = FakeGameEventRepository()
    private val details = EventLinkDetails()
    private val newsHandler = NewsDeepLinkHandler(news, home)
    private val eventHandler = EventDeepLinkHandler(events, home, details)
    private val requests = mutableListOf<DeepLinkRequest>()
    private val links = object : DeepLinkManager {
        override val state = MutableStateFlow(DeepLinkState.IDLE)
        override fun open(request: DeepLinkRequest) { requests += request }
    }

    @BeforeEach
    fun setUp() { Dispatchers.setMain(UnconfinedTestDispatcher()) }

    @AfterEach
    fun tearDown() { Dispatchers.resetMain() }

    @ParameterizedTest
    @EnumSource(NotificationType::class)
    fun `feed forwards the saved link and defers acknowledgement to the gate`(type: NotificationType) = runTest {
        val link = if (type == NotificationType.NEWS) DeepLink.News("n2") else DeepLink.Event("e3")
        repository.notifications.value = listOf(
            Notification("push", "Title", "Body", Instant.EPOCH, false, type, link),
        )
        NotificationsViewModel(router, repository, links).onEvent(NotificationsEvent.OnNotificationClick("push"))
        val request = requests.single() as NotificationOpenRequest
        assertThat(request.deepLink).isEqualTo(link)
        assertThat(request.notificationId).isEqualTo("push")
        assertThat(repository.markedAsRead).isEmpty()
        assertThat(router.executedCommands).isEmpty()
    }

    @Test
    fun `details reuse the matching id regardless of refresh flags and otherwise push`() = runTest {
        news.news = listOf(TestGameEvents.news())
        events.events = listOf(TestGameEvents.event())
        val post = newsHandler.handle(DeepLink.News("n1")) as DeepLinkResult.Execute
        val event = eventHandler.handle(DeepLink.Event("e1")) as DeepLinkResult.Execute
        val stack = NavBackStack<NavKey>(MainShellScreen, NewsDetailScreen("other"), GameDetailScreen("other"))
        val context = Navigation3CommandContext(stack) { error("Unexpected snackbar") }
        post.commands.single().execute(context)
        assertThat(stack.last()).isEqualTo(NewsDetailScreen("n1", forceRefresh = false))
        event.commands.single().execute(context)
        assertThat(stack.last()).isEqualTo(GameDetailScreen("e1"))
        assertThat(details.take("e1")).isEqualTo(events.events.single())
        stack.add(GameDetailScreen("later"))
        event.commands.single().execute(context)
        assertThat(stack.size).isEqualTo(5)
        stack.add(NewsDetailScreen("n1"))
        stack.add(NewsDetailScreen("later"))
        post.commands.single().execute(context)
        assertThat(stack.last()).isEqualTo(NewsDetailScreen("n1"))
        assertThat(post.arrived!!(NewsDetailScreen("n1"))).isTrue()
        assertThat(stack.size).isEqualTo(6)
    }

    @Test
    fun `deleted news missing events and cancelled events return home with a message`() = runTest {
        events.getEventResult = Result.Error(NetworkException.NotFound())
        val missing = eventHandler.handle(DeepLink.Event("e1"))
        events.getEventResult = Result.Success(TestGameEvents.event(status = GameEventStatus.CANCELLED))
        val cancelled = eventHandler.handle(DeepLink.Event("e1"))
        for (result in listOf(missing, cancelled, newsHandler.handle(DeepLink.News("deleted")))) {
            val stack = NavBackStack<NavKey>(MainShellScreen, NewsDetailScreen("other"))
            val context = Navigation3CommandContext(stack) { error("Unexpected snackbar") }
            val commands = (result as DeepLinkResult.Execute).commands
            commands.dropLast(1).forEach { it.execute(context) }
            assertThat(stack.toList()).isEqualTo(listOf(MainShellScreen))
            assertThat(commands.last()).isInstanceOf<ShowSnackbar>()
            assertThat(result.arrived!!(MainShellScreen)).isTrue()
        }
    }

    @Test
    fun `temporary errors with stale data are not interpreted as deletion or success`() = runTest {
        val error = NetworkException.NoInternet()
        news.itemResult = Result.Error(error, TestGameEvents.news())
        events.getEventResult = Result.Error(error)
        assertThat(newsHandler.handle(DeepLink.News("n1"))).isEqualTo(DeepLinkResult.Failed(error))
        assertThat(eventHandler.handle(DeepLink.Event("e1"))).isEqualTo(DeepLinkResult.Failed(error))
    }

    @Test
    fun `legacy feed request remains identifiable without a guessed destination`() = runTest {
        repository.notifications.value = listOf(
            Notification("old", "Title", "Body", Instant.EPOCH, false, NotificationType.NEWS),
        )
        NotificationsViewModel(router, repository, links).onEvent(NotificationsEvent.OnNotificationClick("old"))
        val request = requests.single() as NotificationOpenRequest
        assertThat(request).isEqualTo(NotificationOpenRequest(request.requestId, "old", null))
    }
}
