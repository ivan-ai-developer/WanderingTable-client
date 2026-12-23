package ru.gohasoft.wanderingtable.data.main.remote.api

import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Streaming
import ru.gohasoft.wanderingtable.core.network.SkipBodyLogging

internal interface SupportApi {
    @GET("support")
    @Streaming
    @SkipBodyLogging
    suspend fun getDocument(
        @Query("language") language: String,
        @Query("dark") dark: Boolean,
    ): ResponseBody
}
