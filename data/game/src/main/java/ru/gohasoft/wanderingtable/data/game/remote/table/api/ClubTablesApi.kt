package ru.gohasoft.wanderingtable.data.game.remote.table.api

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import ru.gohasoft.wanderingtable.data.game.remote.table.dto.ClubTableDto
import ru.gohasoft.wanderingtable.data.game.remote.table.dto.CreateTableDto
import ru.gohasoft.wanderingtable.data.game.remote.table.dto.MaintenanceDto
import ru.gohasoft.wanderingtable.data.game.remote.table.dto.ReleaseTableDto

internal interface ClubTablesApi {
    @GET("tables")
    suspend fun getTables(
        @Query("freeOnly") freeOnly: Boolean,
        @Query("startsAt") startsAt: String,
        @Query("endsAt") endsAt: String,
    ): List<ClubTableDto>

    @POST("tables")
    suspend fun create(@Body body: CreateTableDto): ClubTableDto

    @DELETE("tables/{id}")
    suspend fun delete(@Path("id") id: String)

    @POST("tables/{id}/maintenance")
    suspend fun maintain(@Path("id") id: String, @Body body: MaintenanceDto): ClubTableDto

    @POST("tables/{id}/release")
    suspend fun release(@Path("id") id: String, @Body body: ReleaseTableDto): ClubTableDto
}
