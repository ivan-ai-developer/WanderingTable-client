package ru.gohasoft.wanderingtable.core.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.model.news.NewsFeed
import ru.gohasoft.wanderingtable.core.domain.model.news.NewsItem

interface NewsRepository {

    /** Page zero refreshes the feed. Later pages extend the same observable cache. */
    fun getNews(page: Int = 0): Flow<Result<NewsFeed>>

    /**
     * A single post. The server exposes no per-post endpoint, so this reads the feed and picks
     * the match — it fails with `NotFound` when the id is not in it.
     */
    fun getNewsItem(newsId: String, forceRefresh: Boolean = true): Flow<Result<NewsItem>>

    /** A null [newsId] creates a post. Omit both image options to keep the current cover. */
    fun postNews(
        newsId: String?,
        title: String,
        content: String,
        imageUri: String? = null,
        removeImage: Boolean = false,
    ): Flow<Result<NewsItem>>

    fun deleteNews(newsId: String): Flow<Result<Unit>>
}
