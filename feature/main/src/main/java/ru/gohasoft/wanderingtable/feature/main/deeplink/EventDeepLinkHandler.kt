package ru.gohasoft.wanderingtable.feature.main.deeplink

import javax.inject.Inject
import ru.gohasoft.wanderingtable.core.deeplink.DeepLink
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.exception.NetworkException
import ru.gohasoft.wanderingtable.core.domain.exception.UnknownException
import ru.gohasoft.wanderingtable.core.domain.firstSuccessOrErrorResult
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.BackTo
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Forward
import ru.gohasoft.wanderingtable.core.presentation.navigation.deeplink.DeepLinkHandler
import ru.gohasoft.wanderingtable.core.presentation.navigation.deeplink.DeepLinkResult
import ru.gohasoft.wanderingtable.domain.game.model.event.GameEventStatus
import ru.gohasoft.wanderingtable.domain.game.repository.event.GameEventRepository
import ru.gohasoft.wanderingtable.feature.main.R
import ru.gohasoft.wanderingtable.feature.main.screen.gamedetail.GameDetailScreen

internal class EventDeepLinkHandler @Inject constructor(
    private val events: GameEventRepository,
    private val home: HomeTabRequests,
    private val details: EventLinkDetails,
) : DeepLinkHandler<DeepLink.Event> {
    override suspend fun handle(link: DeepLink.Event): DeepLinkResult {
        val result = events.getEvent(link.eventId).firstSuccessOrErrorResult()
        if (result is Result.Error) {
            return if (result.error is NetworkException.NotFound) home.unavailable(R.string.link_event_missing)
            else DeepLinkResult.Failed(result.error)
        }
        val event = result?.data ?: return DeepLinkResult.Failed(UnknownException())
        if (event.id != link.eventId) return DeepLinkResult.Failed(UnknownException())
        if (event.status == GameEventStatus.CANCELLED) return home.unavailable(R.string.event_detail_cancelled)
        details.offer(event)
        val command = BackTo<GameDetailScreen>(
            backupCommand = Forward(GameDetailScreen(link.eventId)),
        ) { it.eventId == link.eventId }
        return DeepLinkResult.Execute(command, arrived = command::matches)
    }
}
