package ru.gohasoft.wanderingtable.data.main.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import ru.gohasoft.wanderingtable.data.main.local.dbo.NewsItemDbo

/** A post opened from a notification has no position in the loaded pages yet. */
private const val DETAIL_ONLY = Int.MAX_VALUE

@Dao
internal interface NewsDao {

    @Query("select * from news where position != $DETAIL_ONLY order by position")
    fun observeNews(): Flow<List<NewsItemDbo>>

    @Query("select * from news where id = :newsId")
    fun observeNewsItem(newsId: String): Flow<NewsItemDbo?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(news: List<NewsItemDbo>)

    @Query("select position from news where id = :id")
    suspend fun positionFor(id: String): Int?

    suspend fun feedPosition(id: String): Int? =
        positionFor(id)?.takeIf { it >= 0 && it != DETAIL_ONLY }

    @Query("select coalesce(min(position) - 1, 0) from news where position != $DETAIL_ONLY")
    suspend fun firstPosition(): Int

    /** Edits keep their place. Only newly published posts go before the current first row. */
    @Transaction
    suspend fun upsert(post: NewsItemDbo, prepend: Boolean = true) {
        val position = positionFor(post.id) ?: if (prepend) firstPosition() else DETAIL_ONLY
        insertAll(listOf(post.copy(position = position)))
    }

    @Query("delete from news where id = :id")
    suspend fun delete(id: String)

    @Query("delete from news")
    suspend fun deleteAll()

    /** A successful first page starts a fresh feed. */
    @Transaction
    suspend fun replaceAll(news: List<NewsItemDbo>) {
        deleteAll()
        insertAll(news)
    }

    @Query("select id from news where id in (:ids) and position != $DETAIL_ONLY")
    suspend fun loadedIds(ids: List<String>): List<String>

    @Transaction
    suspend fun append(news: List<NewsItemDbo>) {
        if (news.isEmpty()) return
        // A new publication can shift a previous page's last post onto the next page.
        val loaded = loadedIds(news.map { it.id }).toSet()
        insertAll(news.filterNot { it.id in loaded })
    }
}
