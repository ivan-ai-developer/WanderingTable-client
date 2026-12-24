package ru.gohasoft.wanderingtable.core.remotecompose.data.remote

import javax.inject.Inject
import retrofit2.HttpException
import ru.gohasoft.wanderingtable.core.data.datasource.withErrorHandling
import ru.gohasoft.wanderingtable.core.domain.exception.NetworkException
import ru.gohasoft.wanderingtable.core.domain.model.remoteui.RemoteUiVariant
import ru.gohasoft.wanderingtable.core.remotecompose.data.remote.api.RemoteUiApi
import ru.gohasoft.wanderingtable.core.remotecompose.data.remote.dto.RemoteUiDto

internal class RemoteUiRemoteDataSource @Inject constructor(
    private val api: RemoteUiApi,
) {
    /** Null denotes a validated 304 for the supplied revision, never an empty 200. */
    suspend fun fetch(variant: RemoteUiVariant, etag: String?): RemoteUiDto? = withErrorHandling {
        if (!ID.matches(variant.id) || variant.language.length !in 1..64) throw NetworkException.BadRequest()
        val validator = etag?.takeIf(TAG::matches)
        val response = api.getDocument(variant.id, variant.language, variant.dark, validator)
        val revision = response.headers()["ETag"]
        if (!response.isSuccessful) {
            response.errorBody()?.close()
            if (response.code() != 304) throw HttpException(response)
            if (validator == null || revision != null && revision != validator) throw NetworkException.Serialization()
            return@withErrorHandling null
        }
        val payload = response.body() ?: throw NetworkException.Serialization()
        payload.use { body ->
            val type = body.contentType()
            if (response.code() != 200 || type?.type != "application" || type.subtype != "octet-stream") {
                throw NetworkException.Serialization()
            }
            // Bound the decoded stream too, including transparent gzip and chunked responses.
            val limit = RemoteUiVariant.MAX_BYTES.toLong()
            val source = body.source()
            if (body.contentLength() > limit || source.request(limit + 1)) throw NetworkException.PayloadTooLarge()
            if (source.exhausted()) throw NetworkException.Serialization()
            RemoteUiDto(source.readByteArray(), revision?.takeIf(TAG::matches))
        }
    }

    private companion object {
        val ID = Regex("[a-z][a-z0-9-]{0,63}")
        val TAG = Regex("(?:W/)?\"[!#-~]{1,128}\"")
    }
}
