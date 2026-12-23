package ru.gohasoft.wanderingtable.data.main.remote

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isTrue
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import retrofit2.Retrofit
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.exception.NetworkException
import ru.gohasoft.wanderingtable.core.domain.firstSuccessOrErrorResult
import ru.gohasoft.wanderingtable.data.main.remote.api.SupportApi
import ru.gohasoft.wanderingtable.data.main.repository.OnlineSupportRepository

class SupportDocumentDownloadTest {
    private val server = MockWebServer()
    private val api = Retrofit.Builder().baseUrl(server.url("/")).build().create(SupportApi::class.java)
    private val repository = OnlineSupportRepository(SupportRemoteDataSource(api))

    @AfterEach
    fun close() = server.shutdown()

    @Test
    fun `requests a localized page and preserves the binary response`() = runTest {
        val bytes = byteArrayOf(0, 1, -1, 0, 42)
        server.enqueue(binaryResponse().setBody(Buffer().write(bytes)))
        val result = repository.getDocument("ru", dark = true).firstSuccessOrErrorResult()
        assertThat(server.takeRequest().path).isEqualTo("/support?language=ru&dark=true")
        assertThat(bytes.contentEquals(result?.data)).isTrue()
    }

    @Test
    fun `rejects empty or non-binary pages and caps streamed responses`() = runTest {
        server.enqueue(binaryResponse().setBody(""))
        server.enqueue(MockResponse().setHeader("Content-Type", "text/html").setBody("<html/>"))
        server.enqueue(binaryResponse().setChunkedBody(Buffer().write(ByteArray(1024 * 1024 + 1)), 8192))
        suspend fun failure() = (repository.getDocument("en", false).firstSuccessOrErrorResult() as Result.Error).error
        assertThat(failure()).isInstanceOf(NetworkException.Serialization::class)
        assertThat(failure()).isInstanceOf(NetworkException.Serialization::class)
        assertThat(failure()).isInstanceOf(NetworkException.PayloadTooLarge::class)
    }

    private fun binaryResponse() = MockResponse().setHeader("Content-Type", "application/octet-stream")
}
