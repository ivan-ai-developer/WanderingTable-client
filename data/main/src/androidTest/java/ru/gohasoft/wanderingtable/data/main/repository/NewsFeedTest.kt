package ru.gohasoft.wanderingtable.data.main.repository

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import ru.gohasoft.wanderingtable.data.main.local.ImageDataSource
import ru.gohasoft.wanderingtable.data.main.local.LocalDataSource
import ru.gohasoft.wanderingtable.data.main.local.db.MainDatabase
import ru.gohasoft.wanderingtable.data.main.remote.RemoteDataSource
import ru.gohasoft.wanderingtable.data.main.remote.api.ClubTablesApi
import ru.gohasoft.wanderingtable.data.main.remote.api.EventsApi
import ru.gohasoft.wanderingtable.data.main.remote.api.GamesApi
import ru.gohasoft.wanderingtable.data.main.remote.api.NotesApi
import ru.gohasoft.wanderingtable.data.main.remote.api.UsersApi
import ru.gohasoft.wanderingtable.data.main.remote.dto.NoteDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.PageDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.UpsertNoteRequestDto

class NewsFeedTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val database = Room.inMemoryDatabaseBuilder(context, MainDatabase::class.java).build()
    private val local = LocalDataSource(
        database.tableScheduleDao(), database.gameDao(), database.gameEventDao(),
        database.newsDao(), database.profileDao(),
    )
    private val api = FeedApi()
    private val retrofit = Retrofit.Builder().baseUrl("https://example.invalid/").build()
    private val remote = RemoteDataSource(
        tablesApi = retrofit.create(ClubTablesApi::class.java),
        gamesApi = retrofit.create(GamesApi::class.java),
        eventsApi = retrofit.create(EventsApi::class.java),
        notesApi = api,
        usersApi = retrofit.create(UsersApi::class.java),
        retrofit = retrofit,
    )
    private val repository = OfflineFirstNewsRepository(remote, local, ImageDataSource(context))

    @After
    fun closeDatabase() = database.close()

    @Test
    fun migratingVersionFourPreservesNativePostsAndAddsAnOptionalCardId() = runBlocking {
        val name = "test-news-${UUID.randomUUID()}.db"
        fun open() = Room.databaseBuilder(context, MainDatabase::class.java, name)
            .addMigrations(MainDatabase.MIGRATION_4_5, MainDatabase.MIGRATION_5_6)
            .build()
        try {
            val original = open()
            try {
                original.openHelper.writableDatabase.apply {
                    execSQL("DROP TABLE news")
                    execSQL(
                        """CREATE TABLE news (
                            id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, content TEXT NOT NULL,
                            createdAt INTEGER NOT NULL, ownerId TEXT NOT NULL, position INTEGER NOT NULL,
                            imageUrl TEXT
                        )""",
                    )
                    execSQL("INSERT INTO news VALUES ('old','News','Text',1,'me',0,'cover')")
                    version = 4
                }
            } finally {
                original.close()
            }
            val migrated = open()
            try {
                val row = migrated.newsDao().observeNews().first().single()
                assertEquals("old", row.id)
                assertEquals("cover", row.imageUrl)
                assertNull(row.cardDocumentId)
                assertNull(row.detailDocumentId)
                migrated.newsDao().upsert(row.copy(cardDocumentId = "club-card", detailDocumentId = "story"))
                assertEquals("story", migrated.newsDao().observeNews().first().single().detailDocumentId)
                assertEquals("club-card", migrated.newsDao().observeNews().first().single().cardDocumentId)
            } finally {
                migrated.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun pagesOverlapWithoutDuplicatesAndDetailLookupsDoNotReorderTheFeed() = runBlocking {
        withTimeout(15_000) {
            val first = repository.getNews().first { !it.isLoading }
            assertEquals(1, first.data?.nextPage)
            assertEquals(listOf(0), api.requests)

            val detail = repository.getNewsItem("c").first { !it.isLoading }
            assertEquals("c", detail.data?.id)
            assertEquals(listOf("a", "b"), local.getNews().first().map { it.id })

            val last = repository.getNews(1).first { !it.isLoading }
            assertEquals(listOf("a", "b", "c"), last.data?.items?.map { it.id })
            assertNull(last.data?.nextPage)
            api.requests.clear()
            repository.getNewsItem("c").first { !it.isLoading }
            assertEquals(listOf(1), api.requests)

            api.pages = listOf(listOf("new"))
            val refreshed = repository.getNews().first { !it.isLoading }
            assertEquals(listOf("new"), refreshed.data?.items?.map { it.id })
            assertNull(refreshed.data?.nextPage)
        }
    }

    @Test
    fun detailReusesDeepLinkRefreshButFetchesOnCacheMiss() = runBlocking {
        withTimeout(15_000) {
            val cold = repository.getNewsItem("c", forceRefresh = false).first { !it.isLoading }
            assertEquals("c", cold.data?.id)
            assertEquals(listOf(0, 1), api.requests)
            api.requests.clear()
            api.offline = true
            val cached = repository.getNewsItem("c", forceRefresh = false).first { !it.isLoading }
            assertTrue(cached.isSuccess)
            assertEquals("c", cached.data?.id)
            assertTrue(api.requests.isEmpty())
            assertTrue(repository.getNewsItem("c").first { !it.isLoading }.isError)
            assertTrue(api.requests.isNotEmpty())
        }
    }

    @Test
    fun failedAppendAndOfflineRefreshPreserveAllLoadedRows() = runBlocking {
        withTimeout(15_000) {
            repository.getNews().first { !it.isLoading }
            api.offline = true
            val failed = repository.getNews(1).first { !it.isLoading }
            assertTrue(failed.isError)
            assertEquals(listOf("a", "b"), failed.data?.items?.map { it.id })
            api.offline = false
            repository.getNews(1).first { !it.isLoading }
            api.offline = true
            val cached = repository.getNews().first { !it.isLoading }
            assertTrue(cached.isError)
            assertEquals("club-card", cached.data?.items?.first()?.cardDocumentId)
            assertNull(cached.data?.items?.last()?.cardDocumentId)
            assertEquals(listOf("a", "b", "c"), cached.data?.items?.map { it.id })
        }
    }

    private class FeedApi : NotesApi {
        var pages = listOf(listOf("a", "b"), listOf("b", "c"))
        var offline = false
        val requests = mutableListOf<Int>()

        override suspend fun getNews(page: Int, size: Int): PageDto<NoteDto> {
            requests += page
            if (offline) throw IOException("Offline")
            return PageDto(
                content = pages[page].map {
                    NoteDto(
                        it, it, createdAt = "2026-12-22T09:00:00Z", ownerId = "me",
                        cardDocumentId = if (it == "a") "club-card" else null,
                    )
                },
                page = page,
                size = size,
                totalPages = pages.size,
            )
        }

        override suspend fun upsertNews(body: UpsertNoteRequestDto): NoteDto = error("Unexpected update")
        override suspend fun deleteNews(id: String): Unit = error("Unexpected deletion")
    }
}
