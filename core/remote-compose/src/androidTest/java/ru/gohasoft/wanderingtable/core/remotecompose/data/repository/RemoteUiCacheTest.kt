package ru.gohasoft.wanderingtable.core.remotecompose.data.repository

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import java.net.UnknownHostException
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.Headers.Companion.headersOf
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import ru.gohasoft.wanderingtable.core.data.cache.AccountIdSource
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.exception.NetworkException
import ru.gohasoft.wanderingtable.core.domain.model.remoteui.RemoteUiVariant
import ru.gohasoft.wanderingtable.core.remotecompose.data.local.RemoteUiLocalDataSource
import ru.gohasoft.wanderingtable.core.remotecompose.data.local.db.RemoteUiDatabase
import ru.gohasoft.wanderingtable.core.remotecompose.data.remote.RemoteUiRemoteDataSource
import ru.gohasoft.wanderingtable.core.remotecompose.data.remote.api.RemoteUiApi

class RemoteUiCacheTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val database = Room.inMemoryDatabaseBuilder(context, RemoteUiDatabase::class.java).build()
    private val current = MutableStateFlow<String?>("alice")
    private val accounts = AccountIdSource { current }
    private val local = RemoteUiLocalDataSource(database.remoteUiDao(), accounts)
    private val page = RemoteUiVariant("support", "ru-RU", false)
    private var response: Response<ResponseBody>? = null
    private var sentTag: String? = null
    private val api = object : RemoteUiApi {
        override suspend fun getDocument(
            id: String, language: String, dark: Boolean, etag: String?,
        ): Response<ResponseBody> {
            sentTag = etag
            return response ?: throw UnknownHostException()
        }
    }
    private val repository = OfflineFirstRemoteUiRepository(accounts, local, RemoteUiRemoteDataSource(api))

    private fun payload(text: String, tag: String) = Response.success(
        text.toResponseBody("application/octet-stream".toMediaType()),
        headersOf("ETag", "\"$tag\""),
    )

    private suspend fun load(variant: RemoteUiVariant = page): Result<String> =
        repository.getDocument(variant) { bytes ->
            bytes.decodeToString().takeIf { it.startsWith("valid:") }
        }.first { !it.isLoading }

    @After
    fun close() = database.close()

    @Test
    fun revalidationUsesOnlyTheLastDecodableRevision() = runBlocking {
        response = payload("valid:first", "v1")
        assertEquals("valid:first", load().data)
        assertNull(sentTag)

        val notModified = okhttp3.Response.Builder()
            .request(Request.Builder().url("https://example.invalid/remote-ui/support").build())
            .protocol(Protocol.HTTP_1_1)
            .code(304)
            .message("Not Modified")
            .build()
        response = Response.error("".toResponseBody(), notModified)
        assertEquals("valid:first", load().data)
        assertEquals("\"v1\"", sentTag)

        response = payload("corrupt", "v2")
        val invalid = load()
        assertTrue(invalid is Result.Error && invalid.error is NetworkException.Serialization)
        assertEquals("valid:first", invalid.data)
        response = payload("valid:replacement", "v3")
        assertEquals("valid:replacement", load().data)
        assertEquals("\"v1\"", sentTag)
        response = null
        val offline = load()
        assertTrue(offline is Result.Error && offline.error is NetworkException.NoInternet)
        assertEquals("valid:replacement", offline.data)
        assertEquals("\"v3\"", sentTag)
        local.save("alice", page, "\"broken\"", byteArrayOf(1))
        response = payload("valid:fixed", "v4")
        assertEquals("valid:fixed", load().data)
        assertNull(sentTag)

        response = Response.error(403, "".toResponseBody())
        assertNull(load().data)
        assertNull(local.read("alice", page))
    }

    @Test
    fun offlineVariantsAreIsolatedAndLogoutRejectsLateWrites() = runBlocking {
        response = payload("valid:alice", "ru-light")
        assertEquals("valid:alice", load().data)
        response = null
        for (different in listOf(page.copy(id = "card"), page.copy(dark = true), page.copy(language = "ru"))) {
            assertNull(load(different).data)
            assertNull(sentTag)
        }
        current.value = "bob"
        assertNull(load().data)
        assertNull(sentTag)
        response = payload("valid:bob", "other")
        assertEquals("valid:bob", load().data)

        current.value = null
        local.clear()
        assertTrue(load() is Result.Error)
        assertTrue(runCatching { local.save("bob", page, null, byteArrayOf(1)) }
            .exceptionOrNull() is NetworkException.Unauthorized)
        assertNull(local.read("alice", page))
        assertNull(local.read("bob", page))
        current.value = "bob"
        response = null
        assertNull(load().data)
    }

    @Test
    fun logoutCancelsActiveRefreshAndClearsVisibleContent() = runBlocking {
        local.save("alice", page, "\"stored\"", "valid:stored".toByteArray())
        val started = CompletableDeferred<Unit>()
        val cancelled = CompletableDeferred<Unit>()
        val delayed = object : RemoteUiApi {
            override suspend fun getDocument(
                id: String, language: String, dark: Boolean, etag: String?,
            ): Response<ResponseBody> {
                started.complete(Unit)
                try {
                    awaitCancellation()
                } finally {
                    cancelled.complete(Unit)
                }
            }
        }
        val slow = OfflineFirstRemoteUiRepository(accounts, local, RemoteUiRemoteDataSource(delayed))
        withTimeout(15_000) {
            val visible = CompletableDeferred<String?>()
            val terminal = async {
                slow.getDocument(page) { it.decodeToString() }.first { result ->
                    if (result.isLoading) visible.complete(result.data)
                    !result.isLoading
                }
            }
            started.await()
            assertEquals("valid:stored", visible.await())
            current.value = null
            local.clear()
            val signedOut = terminal.await()
            assertTrue(signedOut is Result.Error && signedOut.error is NetworkException.Unauthorized)
            assertNull(signedOut.data)
            cancelled.await()
            assertNull(local.read("alice", page))
        }
    }

    @Test
    fun reopeningTheDocumentDatabasePreservesBytesAndValidatorOffline() = runBlocking {
        val name = "test-${UUID.randomUUID()}-${RemoteUiDatabase.NAME}"
        fun open() = Room.databaseBuilder(context, RemoteUiDatabase::class.java, name).build()
        try {
            val before = open()
            try {
                RemoteUiLocalDataSource(before.remoteUiDao(), accounts)
                    .save("alice", page, "\"stored\"", "valid:stored".toByteArray())
            } finally {
                before.close()
            }
            val reopened = open()
            try {
                val cache = RemoteUiLocalDataSource(reopened.remoteUiDao(), accounts)
                val offline = OfflineFirstRemoteUiRepository(accounts, cache, RemoteUiRemoteDataSource(api))
                    .getDocument(page) { it.decodeToString() }.first { !it.isLoading }
                assertEquals("valid:stored", offline.data)
                assertEquals("\"stored\"", sentTag)
            } finally {
                reopened.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun cacheEvictsOldVariantsAndKeepsReplacements() = runBlocking {
        repeat(32) {
            local.save("alice", page.copy(id = "card-$it"), null, byteArrayOf(1))
        }
        val first = page.copy(id = "card-0")
        local.save("alice", first, "\"updated\"", byteArrayOf(2))
        local.save("alice", page, null, byteArrayOf(3))
        assertNull(local.read("alice", page.copy(id = "card-1")))
        assertEquals("\"updated\"", local.read("alice", first)?.etag)
    }
}
