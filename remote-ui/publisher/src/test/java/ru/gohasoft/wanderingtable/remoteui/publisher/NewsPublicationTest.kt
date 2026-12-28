package ru.gohasoft.wanderingtable.remoteui.publisher

import java.io.File
import java.util.UUID
import kotlinx.coroutines.runBlocking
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
import ru.gohasoft.wanderingtable.remoteui.content.newsRegistry
import ru.gohasoft.wanderingtable.remoteui.desktop.Credentials
import ru.gohasoft.wanderingtable.remoteui.desktop.NewsPublication
import ru.gohasoft.wanderingtable.remoteui.desktop.PublicationFailure
import ru.gohasoft.wanderingtable.remoteui.desktop.publicationServer

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NewsPublicationTest {
    private val server = MockWebServer()
    private val endpoint = server.url("/club/").toString()
    private val publisher = NewsPublication(endpoint)
    private val variants by lazy {
        val selected = NewsCatalog(newsRegistry).select("SaturdayCard.kt", File(".").absoluteFile)
        runBlocking { prepareNews(RuntimeEnvironment.getApplication(), selected) }
    }
    private val secret = UUID.randomUUID().toString()
    private val access = UUID.randomUUID().toString()
    private val refresh = UUID.randomUUID().toString()
    private val credentials = Credentials("test@example.invalid", secret.toCharArray())

    @After fun close() = server.shutdown()

    private fun response(code: Int, body: String = "") = MockResponse().setResponseCode(code).setBody(body)
    private fun login() = server.enqueue(response(200, JSONObject()
        .put("accessToken", access).put("refreshToken", refresh).toString()))
    private fun logout() = server.enqueue(response(204))

    private fun index(hashes: Map<String, String> = variants.hashes) = JSONObject().put(
        "binary", JSONObject().put("formatVersion", "1.1.0").put("variants", JSONObject(hashes))
    )

    private fun metadata(version: Int, draft: JSONObject, active: JSONObject? = null, changed: Boolean? = null, id: String = variants.id) {
        val data = JSONObject().put("id", id).put("kind", "COMPONENT")
            .put("draft", draft).put("active", active)
        if (active != null) data.put("activeRevision", "r-$version")
        val body = if (changed == null) data else JSONObject().put("document", data)
            .put("newsId", "note-1").put("changed", changed)
        server.enqueue(response(200, body.toString()).setHeader("ETag", "\"draft-$version\""))
    }

    private fun expectFailure(fragment: String) {
        val failure = runCatching { publisher.withSession(credentials, variants::publish) }.exceptionOrNull()
        assertTrue(failure is PublicationFailure)
        val message = failure!!.message.orEmpty()
        assertTrue(message.contains(fragment))
        assertTrue(listOf(secret, access, refresh).none(message::contains))
        assertTrue(credentials.password.all { it == '\u0000' })
    }

    @Test fun publishBothDocumentsWithOneCommit() {
        val selected = NewsCatalog(newsRegistry).select("SummerTournament.kt", File(".").absoluteFile)
        val pair = runBlocking { prepareNews(RuntimeEnvironment.getApplication(), selected) }
        val detail = requireNotNull(pair.detail)
        val cardIndex = index(pair.hashes)
        login()
        metadata(3, cardIndex, cardIndex, id = pair.id)
        metadata(1, JSONObject(), id = detail.id)
        metadata(2, index(detail.hashes), id = detail.id)
        metadata(4, cardIndex, cardIndex, changed = true, id = pair.id)
        logout()
        assertTrue(publisher.withSession(credentials, pair::publish).changed)
        server.takeRequest()
        assertEquals("/club/remote-ui/${pair.id}/draft", server.takeRequest().path)
        assertEquals("/club/remote-ui/${detail.id}/draft", server.takeRequest().path)
        assertEquals("/club/remote-ui/${detail.id}/variants", server.takeRequest().path)
        val request = server.takeRequest()
        assertEquals("/club/remote-ui/${pair.id}/publish-news", request.path)
        assertEquals("\"draft-3\"", request.getHeader("If-Match"))
        val body = JSONObject(request.body.readUtf8()).getJSONObject("detail")
        assertEquals(detail.id, body.getString("id"))
        assertEquals("\"draft-2\"", body.getString("tag"))
        val hashes = body.getJSONObject("binary").getJSONObject("variants")
        detail.hashes.forEach { (key, hash) -> assertEquals(hash, hashes.getString(key)) }
    }

    @Test fun loginCreateUploadPublishAndLogoutUseTheSameServer() {
        login()
        server.enqueue(response(404))
        metadata(1, JSONObject())
        metadata(2, index())
        metadata(3, index(), index(), changed = true)
        logout()
        assertEquals(PreparedVariants.Publication("note-1", "r-3", true), publisher.withSession(credentials, variants::publish))
        assertTrue(credentials.password.all { it == '\u0000' })
        assertEquals(6, server.requestCount)
        val auth = server.takeRequest()
        assertEquals("/club/auth/login", auth.path)
        assertNull(auth.getHeader("Authorization"))
        val body = JSONObject(auth.body.readUtf8())
        assertEquals(credentials.email, body.getString("email"))
        assertTrue(body.getString("password") == secret)
        val path = "/club/remote-ui/${variants.id}"
        for ((suffix, version) in listOf("/draft" to null, "?kind=COMPONENT" to null,
            "/variants" to 1, "/publish-news" to 2)) {
            val request = server.takeRequest()
            assertEquals(path + suffix, request.path)
            assertTrue(request.getHeader("Authorization") == "Bearer $access")
            assertEquals(version?.let { "\"draft-$it\"" }, request.getHeader("If-Match"))
            if (suffix == "/publish-news") {
                val news = JSONObject(request.body.readUtf8())
                assertEquals(variants.native.title, news.getString("title"))
                assertEquals(variants.native.content, news.getString("content"))
                assertFalse(news.has("imageBase64"))
                val hashes = news.getJSONObject("binary").getJSONObject("variants")
                variants.hashes.forEach { (key, hash) -> assertEquals(hash, hashes.getString(key)) }
            }
        }
        val end = server.takeRequest()
        assertEquals("/club/auth/logout", end.path)
        assertNull(end.getHeader("Authorization"))
        assertTrue(JSONObject(end.body.readUtf8()).getString("refreshToken") == refresh)
    }

    @Test fun unchangedActiveDoesNotPublishAnUnrelatedDraft() {
        login()
        val pending = JSONObject().put("layout", "other")
        metadata(8, pending, index())
        metadata(8, pending, index(), changed = false)
        logout()
        assertEquals(PreparedVariants.Publication("note-1", "r-8", false), publisher.withSession(credentials, variants::publish))
        assertEquals(4, server.requestCount)
        repeat(2) { server.takeRequest() }
        val confirm = server.takeRequest()
        assertTrue(confirm.path!!.endsWith("/publish-news"))
        assertEquals("\"draft-8\"", confirm.getHeader("If-Match"))
    }

    @Test fun anotherPendingDraftIsNotOverwritten() {
        login()
        metadata(8, JSONObject().put("layout", "pending"), JSONObject().put("layout", "published"))
        logout()
        expectFailure("неопубликованные")
        assertEquals(3, server.requestCount)
    }

    @Test fun matchingPendingDraftResumesWithItsOwnVersionAndStopsOnConflict() {
        login()
        metadata(7, index())
        server.enqueue(response(412, secret))
        logout()
        expectFailure("412")
        assertEquals(4, server.requestCount)
        repeat(2) { server.takeRequest() }
        val request = server.takeRequest()
        assertTrue(request.path!!.endsWith("/publish-news"))
        assertEquals("\"draft-7\"", request.getHeader("If-Match"))
    }

    @Test fun existingReleaseUsesFreshVersionForEachMutation() {
        login()
        val old = index(variants.hashes + ("en-light" to "0".repeat(64)))
        metadata(5, old, old)
        metadata(6, index(), old)
        metadata(7, index(), index(), changed = true)
        logout()
        assertEquals(PreparedVariants.Publication("note-1", "r-7", true), publisher.withSession(credentials, variants::publish))
        assertEquals(5, server.requestCount)
        repeat(2) { server.takeRequest() }
        assertEquals("\"draft-5\"", server.takeRequest().getHeader("If-Match"))
        assertEquals("\"draft-6\"", server.takeRequest().getHeader("If-Match"))
    }

    @Test fun nativeOnlyChangePublishesWithoutUploadingTheCard() {
        login()
        metadata(8, index(), index())
        metadata(9, index(), index(), changed = true)
        logout()
        assertEquals(PreparedVariants.Publication("note-1", "r-9", true), publisher.withSession(credentials, variants::publish))
        assertEquals(4, server.requestCount)
        repeat(2) { server.takeRequest() }
        assertTrue(server.takeRequest().path!!.endsWith("/publish-news"))
    }

    @Test fun missingCreatorRoleIsExplainedWithoutRetryingOrExposingSecrets() {
        login()
        metadata(2, index())
        server.enqueue(response(403, secret))
        logout()
        expectFailure("NEWS_CREATOR")
        assertEquals(4, server.requestCount)
    }

    @Test fun ownerFailureEndsSessionWithoutCreatingAnything() {
        login()
        server.enqueue(response(403, access))
        logout()
        expectFailure("CLUB_MANAGER")
        assertEquals(3, server.requestCount)
    }

    @Test fun invalidCredentialsAndMalformedResponsesAreRedacted() {
        server.enqueue(response(401, secret))
        expectFailure("401")
        server.enqueue(response(200, secret + access))
        expectFailure("ответ сервера")
        assertEquals(2, server.requestCount)
    }

    @Test fun refusesRedirectsAndUnsafeDestinations() {
        server.enqueue(response(307).setHeader("Location", server.url("/other")))
        expectFailure("307")
        assertEquals(1, server.requestCount)
        for (invalid in listOf("http://example.org", "http://localhost.example.org", "http://10.0.2.2",
            "https://user@example.org", "https://example.org/?q=x", "https://example.org/#test")) {
            assertTrue(runCatching { publicationServer(invalid) }.isFailure)
        }
        for (valid in listOf("https://example.org/api", "http://localhost:8050", "http://127.0.0.1", "http://[::1]")) {
            publicationServer(valid)
        }
    }
}
