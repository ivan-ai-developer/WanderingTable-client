package ru.gohasoft.wanderingtable.data.game.repository.table

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.Retrofit
import ru.gohasoft.wanderingtable.core.domain.firstSuccessOrErrorResult
import ru.gohasoft.wanderingtable.data.game.local.LocalDataSource
import ru.gohasoft.wanderingtable.data.game.local.db.GameDatabase
import ru.gohasoft.wanderingtable.data.game.remote.RemoteDataSource
import ru.gohasoft.wanderingtable.data.game.remote.catalog.api.GamesApi
import ru.gohasoft.wanderingtable.data.game.remote.event.api.EventsApi
import ru.gohasoft.wanderingtable.data.game.remote.table.api.ClubTablesApi
import ru.gohasoft.wanderingtable.data.game.remote.table.dto.ClubTableDto
import ru.gohasoft.wanderingtable.data.game.remote.table.dto.ReservationDto

class TableWindowsTest {
    @Test
    fun filtersDailySnapshotLocallyAndRequestsExactOvernightWindow() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, GameDatabase::class.java).build()
        try {
            val zone = ZoneId.systemDefault()
            val date = LocalDate.of(2026, 12, 1)
            val day = date.atStartOfDay(zone).toInstant()
            val tomorrow = date.plusDays(1).atStartOfDay(zone).toInstant()
            val slot = day.plusSeconds(36000)
            val calls = mutableListOf<Pair<Instant, Instant>>()
            val stub = Retrofit.Builder().baseUrl("https://example.invalid/").build()
            val api = object : ClubTablesApi by stub.create(ClubTablesApi::class.java) {
                override suspend fun getTables(
                    freeOnly: Boolean, startsAt: String, endsAt: String,
                ): List<ClubTableDto> {
                    check(!freeOnly)
                    calls.add(Instant.parse(startsAt) to Instant.parse(endsAt))
                    val open = ReservationDto("a", "event", null, true, slot.toString(), null)
                    val ended = open.copy(id = "b", startsAt = day.toString(), endsAt = slot.toString())
                    return listOf(
                        ClubTableDto("one", "One", reservations = listOf(open)),
                        ClubTableDto("two", "Two", reservations = listOf(ended)),
                    )
                }
            }
            val remote = RemoteDataSource(
                gamesApi = stub.create(GamesApi::class.java),
                eventsApi = stub.create(EventsApi::class.java),
                tablesApi = api,
            )
            val repo = OnlineClubTableRepository(LocalDataSource(db), remote)
            suspend fun load(start: Instant, end: Instant) =
                repo.getTables(true, start, end, false).firstSuccessOrErrorResult()?.data?.map { it.id }

            assertEquals(listOf("two"), load(slot, slot.plusSeconds(60)))
            assertEquals(listOf("one"), load(day, slot))
            assertEquals(listOf(day to tomorrow), calls)
            val late = tomorrow.plusSeconds(60)
            assertEquals(listOf("two"), load(slot, late))
            assertEquals(listOf(day to tomorrow, slot to late), calls)
        } finally {
            db.close()
        }
    }
}
