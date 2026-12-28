package ru.gohasoft.wanderingtable.gate.fake

import androidx.compose.runtime.Composable
import kotlinx.serialization.Serializable
import ru.gohasoft.wanderingtable.core.deeplink.DeepLink
import ru.gohasoft.wanderingtable.core.presentation.navigation.AppEntryScreens
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.BackTo
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Forward
import ru.gohasoft.wanderingtable.core.presentation.navigation.screen.compose.ComposableScreen

internal class FakeAppEntryScreens : AppEntryScreens {
    override fun home(): ComposableScreen = FakeHomeScreen
    override fun login(): ComposableScreen = FakeLoginScreen
    fun notificationDetails(target: DeepLink): BackTo {
        val screen = detailScreen(target)
        return BackTo<FakeDetailScreen>(Forward(screen)) { it.id == screen.id }
    }

    fun detailScreen(target: DeepLink): FakeDetailScreen = FakeDetailScreen(
        when (target) {
            is DeepLink.News -> "news:${target.newsId}"
            is DeepLink.Event -> "event:${target.eventId}"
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
internal data class FakeDetailScreen(val id: String) : ComposableScreen() {
    @Composable
    override fun Content() = Unit
}
