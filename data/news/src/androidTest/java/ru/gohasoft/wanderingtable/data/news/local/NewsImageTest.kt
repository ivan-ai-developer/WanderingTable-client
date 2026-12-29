package ru.gohasoft.wanderingtable.data.news.local

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import ru.gohasoft.wanderingtable.data.news.local.db.NewsDatabase
import ru.gohasoft.wanderingtable.data.news.local.dbo.NewsItemDbo

@RunWith(AndroidJUnit4::class)
class NewsImageTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun savingAndRemovingCoversPreservesFeedOrder() = runBlocking {
        val database = Room.inMemoryDatabaseBuilder(context, NewsDatabase::class.java).build()
        try {
            val dao = database.newsDao()
            val first = NewsItemDbo("a", "Title", "Text", 2L, "owner", position = 0)
            val second = first.copy(id = "b", createdAt = 1L, position = 1)
            dao.replaceAll(listOf(first, second))
            val url = "https://example.invalid/notes/b/image?v=1"
            dao.upsert(second.copy(position = 0, imageUrl = url))
            assertEquals(url, dao.observeNewsItem("b").first()?.imageUrl)
            dao.upsert(first.copy(id = "c", createdAt = 3L))
            dao.upsert(second.copy(position = 0, imageUrl = null))
            val feed = dao.observeNews().first()
            assertEquals(listOf("c", "a", "b"), feed.map { it.id })
            assertNull(feed.last().imageUrl)
        } finally {
            database.close()
        }
    }
}
