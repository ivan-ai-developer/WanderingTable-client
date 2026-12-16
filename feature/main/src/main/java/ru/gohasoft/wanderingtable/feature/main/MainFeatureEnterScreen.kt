package ru.gohasoft.wanderingtable.feature.main

import ru.gohasoft.wanderingtable.core.presentation.navigation.screen.compose.ComposableScreen
import ru.gohasoft.wanderingtable.feature.main.screen.shell.MainShellScreen
import ru.gohasoft.wanderingtable.core.domain.model.notification.NotificationTarget
import ru.gohasoft.wanderingtable.core.domain.model.notification.NotificationTarget.Event
import ru.gohasoft.wanderingtable.core.domain.model.notification.NotificationTarget.News
import ru.gohasoft.wanderingtable.feature.main.screen.gamedetail.GameDetailScreen
import ru.gohasoft.wanderingtable.feature.main.screen.newsdetail.NewsDetailScreen

object MainFeatureEnterScreen {
    fun notificationDetails(target: NotificationTarget): ComposableScreen = when (target) {
        is News -> NewsDetailScreen(target.noteId)
        is Event -> GameDetailScreen(target.eventId)
    }

    val screen: ComposableScreen
        get() = MainShellScreen
}
