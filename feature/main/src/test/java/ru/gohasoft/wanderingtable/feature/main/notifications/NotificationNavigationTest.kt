package ru.gohasoft.wanderingtable.feature.main.notifications

import assertk.assertThat
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import ru.gohasoft.wanderingtable.core.domain.model.notification.Notification
import ru.gohasoft.wanderingtable.core.domain.model.notification.NotificationTarget
import ru.gohasoft.wanderingtable.core.domain.model.notification.NotificationType
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.OpenLastExistingScreen
import ru.gohasoft.wanderingtable.feature.main.fake.FakeNotificationRepository
import ru.gohasoft.wanderingtable.feature.main.fake.FakeRouter
import ru.gohasoft.wanderingtable.feature.main.screen.gamedetail.GameDetailScreen
import ru.gohasoft.wanderingtable.feature.main.screen.newsdetail.NewsDetailScreen
import ru.gohasoft.wanderingtable.feature.main.screen.notifications.NotificationsEvent
import ru.gohasoft.wanderingtable.feature.main.screen.notifications.NotificationsViewModel

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationNavigationTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: FakeNotificationRepository
    private lateinit var router: FakeRouter

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeNotificationRepository()
        router = FakeRouter()
    }

    @AfterEach
    fun tearDown() { Dispatchers.resetMain() }

    @ParameterizedTest
    @EnumSource(NotificationType::class)
    fun `feed notifications open their saved destination and are marked read`(type: NotificationType) = runTest {
        val target = if (type == NotificationType.NEWS) NotificationTarget.News("n2")
        else NotificationTarget.Event("e3")
        repository.notifications.value = listOf(
            Notification("push", "Title", "Body", Instant.EPOCH, false, type, target),
        )
        val viewModel = NotificationsViewModel(router, repository)
        viewModel.onEvent(NotificationsEvent.OnNotificationClick("push"))
        val screen = (router.executedCommands.single() as OpenLastExistingScreen).screen
        assertThat(screen).isEqualTo(
            if (type == NotificationType.NEWS) NewsDetailScreen("n2") else GameDetailScreen("e3"),
        )
        assertThat(repository.markedAsRead).isEqualTo(listOf("push"))
        assertThat(viewModel.state.value.notifications.single().isRead).isEqualTo(true)
    }

    @Test
    fun `legacy feed notification is marked read without a guessed destination`() = runTest {
        repository.notifications.value = listOf(
            Notification("old", "Title", "Body", Instant.EPOCH, false, NotificationType.NEWS),
        )
        val viewModel = NotificationsViewModel(router, repository)
        viewModel.onEvent(NotificationsEvent.OnNotificationClick("old"))
        assertThat(router.executedCommands).isEmpty()
        assertThat(repository.markedAsRead).isEqualTo(listOf("old"))
    }
}
