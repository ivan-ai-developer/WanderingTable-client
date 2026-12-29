package ru.gohasoft.wanderingtable.data.news.repository

import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import ru.gohasoft.wanderingtable.core.data.repository.ResultFlow
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.exception.NetworkException
import ru.gohasoft.wanderingtable.core.image.ImageDataSource
import ru.gohasoft.wanderingtable.data.news.local.LocalDataSource
import ru.gohasoft.wanderingtable.data.news.mapper.toNewsItem
import ru.gohasoft.wanderingtable.data.news.mapper.toNewsItems
import ru.gohasoft.wanderingtable.data.news.remote.RemoteDataSource
import ru.gohasoft.wanderingtable.data.news.remote.api.NEWS_PAGE_SIZE
import ru.gohasoft.wanderingtable.data.news.remote.dto.UpsertNoteRequestDto
import ru.gohasoft.wanderingtable.domain.news.model.NewsFeed
import ru.gohasoft.wanderingtable.domain.news.model.NewsItem
import ru.gohasoft.wanderingtable.domain.news.repository.NewsRepository

internal class OfflineFirstNewsRepository @Inject constructor(
    private val remoteDataSource: RemoteDataSource,
    private val localDataSource: LocalDataSource,
    private val images: ImageDataSource,
) : NewsRepository {

    override fun getNews(page: Int): Flow<Result<NewsFeed>> = flow {
        // The server page belongs to this refresh. Room edits and overlapping rows change the
        // number of cached posts without changing which page should be requested next.
        var nextPage: Int? = null
        val feed = ResultFlow.offlineFirst(
            query = {
                val next = nextPage
                localDataSource.getNews().map { NewsFeed(it, next) }
            },
            fetch = { remoteDataSource.getNews(page) },
            saveFetchResult = { response, _ ->
                localDataSource.saveNewsPage(response.toNewsItems(), offset = page * NEWS_PAGE_SIZE)
                nextPage = (page + 1).takeIf { it < response.totalPages && response.content.isNotEmpty() }
            },
        )
        emitAll(feed)
    }

    /** Looking up a single post must leave the loaded pages and their order intact. */
    override fun getNewsItem(newsId: String, forceRefresh: Boolean): Flow<Result<NewsItem>> = ResultFlow.offlineFirst(
        query = { localDataSource.getNewsItem(newsId) },
        shouldFetch = { forceRefresh || it == null },
        fetch = {
            val page = (localDataSource.newsPosition(newsId) ?: 0) / NEWS_PAGE_SIZE
            remoteDataSource.findNewsItem(newsId, page)?.toNewsItem()
        },
        saveFetchResult = { post, _ ->
            if (post == null) {
                localDataSource.deleteNewsItem(newsId)
                throw NetworkException.NotFound()
            }
            localDataSource.saveNewsItem(post, prepend = false)
        },
    )

    override fun postNews(
        newsId: String?,
        title: String,
        content: String,
        imageUri: String?,
        removeImage: Boolean,
    ): Flow<Result<NewsItem>> = ResultFlow.onlineOnly {
        val request = UpsertNoteRequestDto(
            id = newsId,
            title = title,
            content = content,
            imageBase64 = imageUri?.let { images.encode(it, maxEdge = 1600, maxBytes = 2 * 1024 * 1024) },
            removeImage = removeImage,
        )
        val post = remoteDataSource.upsertNews(request).toNewsItem()
        localDataSource.saveNewsItem(post, prepend = newsId == null)
        post
    }

    override fun deleteNews(newsId: String): Flow<Result<Unit>> = ResultFlow.onlineOnly {
        remoteDataSource.deleteNews(newsId)
        localDataSource.deleteNewsItem(newsId)
    }
}
