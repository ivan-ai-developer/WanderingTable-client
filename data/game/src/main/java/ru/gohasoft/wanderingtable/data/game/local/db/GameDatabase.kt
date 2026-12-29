package ru.gohasoft.wanderingtable.data.game.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import ru.gohasoft.wanderingtable.data.game.local.catalog.dao.GameDao
import ru.gohasoft.wanderingtable.data.game.local.catalog.dbo.GameDbo
import ru.gohasoft.wanderingtable.data.game.local.event.dao.GameEventDao
import ru.gohasoft.wanderingtable.data.game.local.event.dbo.GameEventDbo
import ru.gohasoft.wanderingtable.data.game.local.event.dbo.GameEventScopeDbo
import ru.gohasoft.wanderingtable.data.game.local.history.dao.HistoryDao
import ru.gohasoft.wanderingtable.data.game.local.history.dbo.HistoryEntryDbo
import ru.gohasoft.wanderingtable.data.game.local.history.dbo.HistoryMemberDbo
import ru.gohasoft.wanderingtable.data.game.local.history.dbo.HistoryPageDbo
import ru.gohasoft.wanderingtable.data.game.local.history.dbo.HistoryPlayerDbo
import ru.gohasoft.wanderingtable.data.game.local.history.dbo.HistoryReservationDbo
import ru.gohasoft.wanderingtable.data.game.local.history.dbo.HistoryTableDbo
import ru.gohasoft.wanderingtable.data.game.local.table.dao.ScheduleDao
import ru.gohasoft.wanderingtable.data.game.local.table.dbo.ScheduleReservationDbo
import ru.gohasoft.wanderingtable.data.game.local.table.dbo.ScheduleTableDbo
import ru.gohasoft.wanderingtable.data.game.local.table.dbo.ScheduleWindowDbo

@Database(
    entities = [
        GameDbo::class,
        GameEventDbo::class,
        GameEventScopeDbo::class,
        HistoryPageDbo::class,
        HistoryEntryDbo::class,
        HistoryPlayerDbo::class,
        HistoryMemberDbo::class,
        ScheduleWindowDbo::class,
        ScheduleTableDbo::class,
        ScheduleReservationDbo::class,
        HistoryTableDbo::class,
        HistoryReservationDbo::class,
    ],
    version = 1,
    exportSchema = true,
)
internal abstract class GameDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao
    abstract fun gameEventDao(): GameEventDao
    abstract fun historyDao(): HistoryDao
    abstract fun scheduleDao(): ScheduleDao

    companion object {
        const val NAME = "game.db"
    }
}
