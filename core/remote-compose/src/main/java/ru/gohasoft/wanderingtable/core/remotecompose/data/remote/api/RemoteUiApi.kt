package ru.gohasoft.wanderingtable.core.remotecompose.data.remote.api

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming
import ru.gohasoft.wanderingtable.core.network.SkipBodyLogging

internal interface RemoteUiApi {
    @GET("remote-ui/{id}")
    @Streaming
    @SkipBodyLogging
    suspend fun getDocument(
        @Path("id") id: String,
        @Query("language") language: String,
        @Query("dark") dark: Boolean,
        @Header("If-None-Match") etag: String?,
    ): Response<ResponseBody>
}
