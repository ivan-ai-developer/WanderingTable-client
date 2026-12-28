package ru.gohasoft.wanderingtable.core.presentation.navigation.deeplink

import kotlinx.coroutines.flow.StateFlow
import ru.gohasoft.wanderingtable.core.deeplink.DeepLink
import ru.gohasoft.wanderingtable.core.deeplink.DeepLinkRequest
import ru.gohasoft.wanderingtable.core.domain.exception.AppException
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Command
import ru.gohasoft.wanderingtable.core.presentation.navigation.screen.compose.ComposableScreen

interface DeepLinkManager {
    val state: StateFlow<DeepLinkState>
    fun open(request: DeepLinkRequest)
    fun open(deepLink: DeepLink) = open(DeepLinkRequest.Direct(deepLink))
}

enum class DeepLinkState { IDLE, WAITING_FOR_SESSION, PROCESSING }

fun interface DeepLinkHandler<T : DeepLink> {
    suspend fun handle(link: T): DeepLinkResult
}

sealed interface DeepLinkResult {
    /** A destination can require acknowledgement from NavDisplay before the source is notified. */
    class Execute(
        vararg val commands: Command,
        val arrived: ((ComposableScreen) -> Boolean)? = null,
    ) : DeepLinkResult

    data object Completed : DeepLinkResult
    data class Failed(val error: AppException) : DeepLinkResult
}
