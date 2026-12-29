package ru.gohasoft.wanderingtable.data.game.local

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.gohasoft.wanderingtable.core.network.dto.PageDto
import ru.gohasoft.wanderingtable.data.game.local.catalog.dbo.GameDbo
import ru.gohasoft.wanderingtable.data.game.local.db.GameDatabase
import ru.gohasoft.wanderingtable.data.game.mapper.event.toGameEvent
import ru.gohasoft.wanderingtable.data.game.mapper.history.toSnapshot
import ru.gohasoft.wanderingtable.data.game.mapper.table.toClubTable
import ru.gohasoft.wanderingtable.data.game.remote.event.dto.EventDto
import ru.gohasoft.wanderingtable.data.game.remote.event.dto.EventMemberDto
import ru.gohasoft.wanderingtable.data.game.remote.table.dto.ClubTableDto
import ru.gohasoft.wanderingtable.data.game.remote.table.dto.ReservationDto

class GameDatabaseTest {
    @Test
    fun pageAndWindowParentsSurviveEmptyResponsesAndCatalogRefresh() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, GameDatabase::class.java).build()
        try {
            val local = LocalDataSource(db)
            val start = Instant.parse("2026-03-01T22:00:00Z")
            val end = start.plusSeconds(86400)
            val booking = ReservationDto("r", "event", "Chess", true, start.toString(), null)
            val table = ClubTableDto("table", "Table", reservations = listOf(booking))
            val dto = EventDto(
                id = "event", type = "REGULAR_GAME", title = "Chess", gameId = "game",
                creatorId = "user", status = "FINISHED", createdAt = start.toString(),
                participants = listOf("two", "one"), tables = listOf(table), tableNumber = 3,
                members = listOf(EventMemberDto("one", "Alice", 2, 1, 3, true)),
            )
            val page = PageDto(listOf(dto), totalPages = 2)
            local.saveHistory(page.toSnapshot("user", 0))
            local.saveHistory(page.copy(page = 1, content = emptyList()).toSnapshot("user", 1))
            assertTrue(local.history("user", 1).first()!!.games.isEmpty())
            assertNull(local.history("user", 2).first())
            val secondEnd = end.plusSeconds(3600)
            local.saveTables(start, end, listOf(table.toClubTable()))
            local.saveTables(start, secondEnd, listOf(table.toClubTable()))
            local.saveTables(start, secondEnd, emptyList())
            assertTrue(local.tables(start, secondEnd).first()!!.isEmpty())

            val active = dto.copy(status = "PLANNED").toGameEvent()
            local.saveEvents("club", listOf(active), emptyList())
            local.saveEvents("user", listOf(active), emptyList())
            local.saveEvents("club", emptyList(), listOf(active.id))
            assertEquals("Chess", local.getEvents("user").first().single().title)
            db.gameDao().replaceAll(listOf(GameDbo("game", "Go", "", 2, 2, "POINTS")))
            db.gameDao().replaceAll(emptyList())
            assertEquals("event", local.getEvents("user").first().single().id)
            assertEquals(dto.toGameEvent(), local.history("user", 0).first()!!.games.single())
            assertEquals(listOf(table.toClubTable()), local.tables(start, end).first())

            local.saveHistory(page.copy(content = emptyList()).toSnapshot("user", 0))
            assertTrue(local.history("user", 0).first()!!.games.isEmpty())
            local.clear()
            assertNull(local.history("user", 0).first())
            assertNull(local.tables(start, end).first())
            assertTrue(local.getEvents("user").first().isEmpty())
        } finally {
            db.close()
        }
    }
}
