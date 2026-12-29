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
import ru.gohasoft.wanderingtable.domain.news.repository.NewsRepository
import ru.gohasoft.wanderingtable.feature.main.R
import ru.gohasoft.wanderingtable.feature.main.screen.newsdetail.NewsDetailScreen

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
