package ru.gohasoft.wanderingtable.data.main.remote

import javax.inject.Inject
import ru.gohasoft.wanderingtable.core.data.datasource.withErrorHandling
import ru.gohasoft.wanderingtable.core.domain.exception.NetworkException
import ru.gohasoft.wanderingtable.data.main.remote.api.SupportApi

internal class SupportRemoteDataSource @Inject constructor(
    private val api: SupportApi,
) {
    suspend fun getDocument(language: String, dark: Boolean): ByteArray = withErrorHandling {
        api.getDocument(language, dark).use { body ->
            val type = body.contentType()
            if (type?.type != "application" || type.subtype != "octet-stream") {
                throw NetworkException.Serialization()
            }
            // Limit the decoded stream even for chunked or compressed responses.
            val source = body.source()
            if (body.contentLength() > MAX_BYTES || source.request(MAX_BYTES + 1)) {
                throw NetworkException.PayloadTooLarge()
            }
            if (source.exhausted()) throw NetworkException.Serialization()
            source.readByteArray()
        }
    }

    private companion object {
        const val MAX_BYTES = 1024L * 1024
    }
}
