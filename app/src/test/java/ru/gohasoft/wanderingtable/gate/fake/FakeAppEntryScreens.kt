package ru.gohasoft.wanderingtable.gate.fake

import androidx.compose.runtime.Composable
import kotlinx.serialization.Serializable
import ru.gohasoft.wanderingtable.core.domain.model.notification.NotificationTarget
import ru.gohasoft.wanderingtable.core.presentation.navigation.AppEntryScreens
import ru.gohasoft.wanderingtable.core.presentation.navigation.screen.compose.ComposableScreen

internal class FakeAppEntryScreens : AppEntryScreens {
    override fun home(): ComposableScreen = FakeHomeScreen
    override fun login(): ComposableScreen = FakeLoginScreen
    override fun notificationDetails(target: NotificationTarget): ComposableScreen = FakeDetailScreen(
        when (target) {
            is NotificationTarget.News -> "news:${target.noteId}"
            is NotificationTarget.Event -> "event:${target.eventId}"
        },
    )
}

@Serializable
private data object FakeHomeScreen : ComposableScreen() {
    @Composable
    override fun Content() = Unit
}

@Serializable
private data object FakeLoginScreen : ComposableScreen() {
    @Composable
    override fun Content() = Unit
}


@Serializable
private data class FakeDetailScreen(val id: String) : ComposableScreen() {
    @Composable
    override fun Content() = Unit
}
