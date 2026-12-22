package ru.gohasoft.wanderingtable.data.main.repository

import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.gohasoft.wanderingtable.core.data.repository.ResultFlow
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.model.event.ClubTable
import ru.gohasoft.wanderingtable.core.domain.repository.ClubTableRepository
import ru.gohasoft.wanderingtable.data.main.local.LocalDataSource
import ru.gohasoft.wanderingtable.data.main.mapper.toClubTable
import ru.gohasoft.wanderingtable.data.main.remote.RemoteDataSource
import ru.gohasoft.wanderingtable.data.main.remote.dto.ClubTableDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.CreateTableDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.MaintenanceDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.ReleaseTableDto

/** Availability is checked online and checked again inside the publication transaction. */
internal class OnlineClubTableRepository @Inject constructor(
    private val local: LocalDataSource,
    private val remote: RemoteDataSource,
) : ClubTableRepository {
    override fun getTables(freeOnly: Boolean, start: Instant, end: Instant, forceRefresh: Boolean): Flow<Result<List<ClubTable>>> {
        // Share a daily snapshot with the admin calendar for requests within one day.
        val zone = ZoneId.systemDefault()
        val day = start.atZone(zone).toLocalDate()
        val midnight = day.plusDays(1).atStartOfDay(zone).toInstant()
        val from = if (end <= midnight) day.atStartOfDay(zone).toInstant() else start
        val until = if (end <= midnight) midnight else end
        val scope = "$from/$until"
        return ResultFlow.offlineFirst(
            query = {
                local.observeSchedule(scope).distinctUntilChanged().map { payload ->
                    payload?.let { Json.decodeFromString<List<ClubTableDto>>(it) }?.map { dto ->
                        val table = dto.toClubTable()
                        table.copy(reservations = table.reservations.filter { booking ->
                            booking.startsAt < end && (booking.endsAt?.let { it > start } ?: true)
                        })
                    }?.filter { !freeOnly || it.reservations.isEmpty() }
                }
            },
            fetch = { remote.getTables(false, from.toString(), until.toString()) },
            saveFetchResult = { tables, _ -> local.saveSchedule(scope, Json.encodeToString(tables)) },
            shouldFetch = { forceRefresh || it == null },
        )
    }

    override fun create(name: String, description: String) = ResultFlow.onlineOnly {
        remote.createTable(CreateTableDto(name, description)).toClubTable()
    }

    override fun delete(id: String) = ResultFlow.onlineOnly { remote.deleteTable(id) }

    override fun maintain(id: String, start: Instant, end: Instant?) = ResultFlow.onlineOnly {
        remote.maintainTable(id, MaintenanceDto(start.toString(), end?.toString())).toClubTable()
    }

    override fun release(id: String, reservationId: String, expectedEventId: String, confirmed: Boolean) = ResultFlow.onlineOnly {
        remote.releaseTable(id, ReleaseTableDto(reservationId, expectedEventId, confirmed)).toClubTable()
    }
}
