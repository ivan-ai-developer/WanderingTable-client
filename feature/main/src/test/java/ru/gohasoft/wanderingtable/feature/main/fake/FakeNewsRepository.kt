package ru.gohasoft.wanderingtable.feature.main.fake

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.exception.NetworkException
import ru.gohasoft.wanderingtable.core.domain.model.news.NewsFeed
import ru.gohasoft.wanderingtable.core.domain.model.news.NewsItem
import ru.gohasoft.wanderingtable.core.domain.repository.NewsRepository

internal class FakeNewsRepository : NewsRepository {

    var news: List<NewsItem> = emptyList()
    var getNewsResult: Result<NewsFeed>? = null
    val requestedPages = mutableListOf<Int>()
    val pages = mutableMapOf<Int, Flow<Result<NewsFeed>>>()
    var postNewsResult: Result<NewsItem> = Result.Success(null)
    val postedNews = mutableListOf<PostedNews>()

    override fun getNews(page: Int): Flow<Result<NewsFeed>> {
        requestedPages += page
        return pages[page] ?: flowOf(getNewsResult ?: Result.Success(NewsFeed(news, nextPage = null)))
    }

    val itemRefreshes = mutableListOf<Boolean>()
    var itemResult: Result<NewsItem>? = null

    override fun getNewsItem(newsId: String, forceRefresh: Boolean): Flow<Result<NewsItem>> {
        itemRefreshes += forceRefresh
        itemResult?.let { return flowOf(it) }
        val item = news.firstOrNull { it.id == newsId }
        return flowOf(if (item == null) Result.Error(NetworkException.NotFound()) else Result.Success(item))
    }

    override fun postNews(
        newsId: String?,
        title: String,
        content: String,
        imageUri: String?,
        removeImage: Boolean,
    ): Flow<Result<NewsItem>> {
        postedNews += PostedNews(newsId, title, content, imageUri, removeImage)
        return flowOf(postNewsResult)
    }

    override fun deleteNews(newsId: String): Flow<Result<Unit>> = flowOf(Result.Success(Unit))

    internal data class PostedNews(
        val newsId: String?,
        val title: String,
        val content: String,
        val imageUri: String?,
        val removeImage: Boolean,
    )
}
