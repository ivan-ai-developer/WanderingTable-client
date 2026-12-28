package ru.gohasoft.wanderingtable.remoteui.publisher

import java.util.Base64
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteDocument
import ru.gohasoft.wanderingtable.remoteui.content.SUPPORT_PHONE
import ru.gohasoft.wanderingtable.remoteui.desktop.PublicationFailure

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SupportPublicationTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private val server = MockWebServer()
    private val base = server.url("/club/")
    private val client = OkHttpClient()
    private val number = SUPPORT_PHONE

    @After fun close() = server.shutdown()

    private fun metadata(
        version: Int, draft: JSONObject, active: JSONObject, phone: String? = "+44 20 7946 0123",
    ) {
        val info = JSONObject().put("id", "support").put("kind", "SCREEN")
            .put("draft", draft).put("active", active).put("activeRevision", "r-$version")
            .put("supportPhone", phone)
        server.enqueue(MockResponse().setBody(info.toString()).setHeader("ETag", "\"draft-$version\""))
    }

    private fun index(variants: RemoteVariants) = JSONObject().put(
        "binary", JSONObject().put("formatVersion", RemoteVariants.FORMAT).put("variants", JSONObject(variants.hashes))
    )

    @Test fun sourcePhoneIsUsedInAllFourVariantsAndRepeatOnlyReadsMetadata() {
        val documents = runBlocking { prepareSupport(app, number) }
        val wanted = index(documents)
        val old = JSONObject().put("layout", "v1")
        server.enqueue(MockResponse().setResponseCode(404))
        metadata(1, old, old)
        metadata(2, wanted, old)
        metadata(3, wanted, wanted)
        metadata(3, wanted, wanted)
        assertEquals(SupportVariants.Result("r-3", true), publishSupport(app, client, base))
        assertEquals(SupportVariants.Result("r-3", false), publishSupport(app, client, base))
        assertEquals(5, server.requestCount)
        val path = "/club/remote-ui/support"
        assertEquals("$path/draft", server.takeRequest().path)
        assertEquals("$path?kind=SCREEN", server.takeRequest().path)
        val put = server.takeRequest()
        assertEquals("$path/variants", put.path)
        assertEquals("\"draft-1\"", put.getHeader("If-Match"))
        val body = JSONObject(put.body.readUtf8())
        assertEquals("SCREEN", body.getString("kind"))
        assertEquals("support", body.getString("id"))
        assertEquals(number, body.getString("supportPhone"))
        for ((key, hash) in documents.hashes) {
            val part = body.getJSONObject("variants").getJSONObject(key)
            assertEquals(hash, part.getString("sha256"))
            val bytes = Base64.getDecoder().decode(part.getString("data"))
            assertNotNull(RemoteDocument.decode(bytes))
            val text = bytes.decodeToString()
            assertTrue(text.contains(number))
            assertTrue(text.contains(number.replace(" ", "")))
            assertTrue(text.contains(if (key.startsWith("ru")) "Позвонить в клуб" else "Call the club"))
        }
        val publish = server.takeRequest()
        assertEquals("$path/publish", publish.path)
        assertEquals("\"draft-2\"", publish.getHeader("If-Match"))
        assertEquals("$path/draft", server.takeRequest().path)
    }

    @Test fun serverPhoneIsOptionalAndConflictsNeverOverwriteTheServer() {
        val old = JSONObject().put("layout", "old")
        val pending = JSONObject().put("layout", "different")
        val wanted = index(runBlocking { prepareSupport(app, number) })
        fun failure(message: String) {
            val e = runCatching { publishSupport(app, client, base) }.exceptionOrNull()
            assertTrue(e is PublicationFailure && message in e.message.orEmpty())
        }
        metadata(1, wanted, wanted, null)
        assertFalse(publishSupport(app, client, base).changed)
        metadata(2, pending, old)
        failure("неопубликованные")
        metadata(3, wanted, old)
        server.enqueue(MockResponse().setResponseCode(412))
        failure("412")
        assertEquals(4, server.requestCount)
        repeat(3) { assertTrue(server.takeRequest().path!!.endsWith("/draft")) }
        val request = server.takeRequest()
        assertEquals("/club/remote-ui/support/publish", request.path)
        assertEquals("\"draft-3\"", request.getHeader("If-Match"))
    }
}
