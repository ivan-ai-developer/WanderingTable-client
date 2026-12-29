package ru.gohasoft.wanderingtable.data.news.local

import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.gohasoft.wanderingtable.core.data.cache.CacheCleaner
import ru.gohasoft.wanderingtable.data.news.local.db.dao.NewsDao
import ru.gohasoft.wanderingtable.data.news.mapper.toNewsItem
import ru.gohasoft.wanderingtable.data.news.mapper.toNewsItemDbo
import ru.gohasoft.wanderingtable.data.news.mapper.toNewsItemDbos
import ru.gohasoft.wanderingtable.data.news.mapper.toNewsItemsFromCache
import ru.gohasoft.wanderingtable.domain.news.model.NewsItem

internal class LocalDataSource @Inject constructor(
    private val newsDao: NewsDao,
) : CacheCleaner {
    fun getNews(): Flow<List<NewsItem>> = newsDao.observeNews().map { it.toNewsItemsFromCache() }

    fun getNewsItem(newsId: String): Flow<NewsItem?> =
        newsDao.observeNewsItem(newsId).map { it?.toNewsItem() }

    suspend fun saveNewsPage(news: List<NewsItem>, offset: Int) {
        val rows = news.toNewsItemDbos(offset)
        if (offset == 0) newsDao.replaceAll(rows) else newsDao.append(rows)
    }

    suspend fun newsPosition(id: String): Int? = newsDao.feedPosition(id)

    suspend fun saveNewsItem(post: NewsItem, prepend: Boolean) =
        newsDao.upsert(post.toNewsItemDbo(position = 0), prepend)

    suspend fun deleteNewsItem(id: String) = newsDao.delete(id)

    override suspend fun clear() = newsDao.deleteAll()
}
