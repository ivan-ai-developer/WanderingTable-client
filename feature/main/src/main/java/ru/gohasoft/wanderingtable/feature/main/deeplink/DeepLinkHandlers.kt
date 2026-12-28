package ru.gohasoft.wanderingtable.feature.main.deeplink

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.ClassKey
import dagger.multibindings.IntoMap
import javax.inject.Inject
import ru.gohasoft.wanderingtable.core.deeplink.DeepLink
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.exception.NetworkException
import ru.gohasoft.wanderingtable.core.domain.exception.UnknownException
import ru.gohasoft.wanderingtable.core.domain.firstSuccessOrErrorResult
import ru.gohasoft.wanderingtable.core.domain.model.event.GameEventStatus
import ru.gohasoft.wanderingtable.core.domain.repository.GameEventRepository
import ru.gohasoft.wanderingtable.core.domain.repository.NewsRepository
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.BackTo
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Forward
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.NewRoot
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.ShowSnackbar
import ru.gohasoft.wanderingtable.core.presentation.navigation.deeplink.DeepLinkHandler
import ru.gohasoft.wanderingtable.core.presentation.navigation.deeplink.DeepLinkResult
import ru.gohasoft.wanderingtable.core.presentation.utils.SnackbarScreenConfig
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource.StringResource
import ru.gohasoft.wanderingtable.feature.main.R
import ru.gohasoft.wanderingtable.feature.main.screen.gamedetail.GameDetailScreen
import ru.gohasoft.wanderingtable.feature.main.screen.newsdetail.NewsDetailScreen
import ru.gohasoft.wanderingtable.feature.main.screen.shell.MainShellScreen

@Module
@InstallIn(ActivityRetainedComponent::class)
internal interface DeepLinkHandlers {
    @Binds @IntoMap @ClassKey(DeepLink.News::class)
    fun news(handler: NewsDeepLinkHandler): DeepLinkHandler<*>

    @Binds @IntoMap @ClassKey(DeepLink.Event::class)
    fun event(handler: EventDeepLinkHandler): DeepLinkHandler<*>
}

internal class NewsDeepLinkHandler @Inject constructor(
    private val news: NewsRepository,
    private val home: HomeTabRequests,
) : DeepLinkHandler<DeepLink.News> {
    override suspend fun handle(link: DeepLink.News): DeepLinkResult {
        val result = news.getNewsItem(link.newsId).firstSuccessOrErrorResult()
        if (result is Result.Error) {
            return if (result.error is NetworkException.NotFound) home.unavailable(R.string.link_news_deleted)
            else DeepLinkResult.Failed(result.error)
        }
        if (result?.data?.id != link.newsId) return DeepLinkResult.Failed(UnknownException())
        val command = BackTo<NewsDetailScreen>(
            backupCommand = Forward(NewsDetailScreen(link.newsId, forceRefresh = false)),
        ) { it.newsId == link.newsId }
        return DeepLinkResult.Execute(command, arrived = command::matches)
    }
}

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

private fun HomeTabRequests.unavailable(messageId: Int): DeepLinkResult {
    return DeepLinkResult.Execute(
        NewRoot(MainShellScreen),
        { selectHome() },
        ShowSnackbar(SnackbarScreenConfig { message(StringResource(messageId)) }),
        arrived = { it == MainShellScreen },
    )
}
