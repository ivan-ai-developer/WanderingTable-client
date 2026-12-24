package ru.gohasoft.wanderingtable.core.remotecompose.data.remote

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isTrue
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import retrofit2.Retrofit
import ru.gohasoft.wanderingtable.core.domain.exception.NetworkException
import ru.gohasoft.wanderingtable.core.domain.model.remoteui.RemoteUiVariant
import ru.gohasoft.wanderingtable.core.remotecompose.data.remote.api.RemoteUiApi

class RemoteUiDocumentDownloadTest {
    private val server = MockWebServer()
    private val api = Retrofit.Builder().baseUrl(server.url("/")).build().create(RemoteUiApi::class.java)
    private val remote = RemoteUiRemoteDataSource(api)

    @AfterEach
    fun close() = server.shutdown()

    @Test
    fun `requests a localized page and preserves the binary response`() = runTest {
        val bytes = byteArrayOf(0, 1, -1, 0, 42)
        server.enqueue(binaryResponse().setBody(Buffer().write(bytes)))
        val result = remote.fetch(RemoteUiVariant("support", "ru", dark = true), null)
        assertThat(server.takeRequest().path).isEqualTo("/remote-ui/support?language=ru&dark=true")
        assertThat(bytes.contentEquals(result?.bytes)).isTrue()
    }

    @Test
    fun `uses a relative component path and preserves the quoted ETag`() = runTest {
        val variant = RemoteUiVariant("club-card", "fr-FR", false)
        server.enqueue(binaryResponse().setHeader("ETag", "\"a\"").setBody("abc"))
        val first = remote.fetch(variant, null)
        assertThat(first?.etag).isEqualTo("\"a\"")
        assertThat(server.takeRequest().path).isEqualTo("/remote-ui/club-card?language=fr-FR&dark=false")
        server.enqueue(MockResponse().setResponseCode(304))
        assertThat(remote.fetch(variant, first?.etag) == null).isTrue()
        assertThat(server.takeRequest().getHeader("If-None-Match")).isEqualTo("\"a\"")
        server.enqueue(MockResponse().setResponseCode(304))
        assertThat(runCatching { remote.fetch(variant, null) }.exceptionOrNull())
            .isNotNull().isInstanceOf(NetworkException.Serialization::class)
        assertThat(runCatching { remote.fetch(variant.copy(id = "https://invalid"), null) }.exceptionOrNull())
            .isNotNull().isInstanceOf(NetworkException.BadRequest::class)
    }

    @Test
    fun `rejects empty or non-binary pages and caps streamed responses`() = runTest {
        server.enqueue(binaryResponse().setBody(""))
        server.enqueue(MockResponse().setHeader("Content-Type", "text/html").setBody("<html/>"))
        server.enqueue(binaryResponse().setChunkedBody(Buffer().write(ByteArray(1024 * 1024 + 1)), 8192))
        suspend fun failure() = runCatching {
            remote.fetch(RemoteUiVariant("support", "en", false), null)
        }.exceptionOrNull() ?: error("Expected the download to fail")
        assertThat(failure()).isInstanceOf(NetworkException.Serialization::class)
        assertThat(failure()).isInstanceOf(NetworkException.Serialization::class)
        assertThat(failure()).isInstanceOf(NetworkException.PayloadTooLarge::class)
    }

    private fun binaryResponse() = MockResponse().setHeader("Content-Type", "application/octet-stream")
}
