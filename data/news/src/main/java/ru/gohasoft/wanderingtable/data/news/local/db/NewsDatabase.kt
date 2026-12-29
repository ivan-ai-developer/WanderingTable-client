package ru.gohasoft.wanderingtable.data.news.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import ru.gohasoft.wanderingtable.data.news.local.db.dao.NewsDao
import ru.gohasoft.wanderingtable.data.news.local.dbo.NewsItemDbo

@Database(
    entities = [
        NewsItemDbo::class,
    ],
    version = 1,
    exportSchema = true,
)
internal abstract class NewsDatabase : RoomDatabase() {
    abstract fun newsDao(): NewsDao

    companion object {
        const val NAME = "news.db"
    }
}
