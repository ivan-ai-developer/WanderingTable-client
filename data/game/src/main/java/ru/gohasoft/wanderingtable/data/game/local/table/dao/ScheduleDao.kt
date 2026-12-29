package ru.gohasoft.wanderingtable.data.game.local.table.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import ru.gohasoft.wanderingtable.data.game.local.table.dbo.ScheduleReservationDbo
import ru.gohasoft.wanderingtable.data.game.local.table.dbo.ScheduleSnapshot
import ru.gohasoft.wanderingtable.data.game.local.table.dbo.ScheduleTableDbo
import ru.gohasoft.wanderingtable.data.game.local.table.dbo.ScheduleWindowDbo

@Dao
internal interface ScheduleDao {
    @Transaction
    @Query("SELECT * FROM table_schedule_windows WHERE startsAt = :start AND endsAt = :end")
    fun observe(start: String, end: String): Flow<ScheduleSnapshot?>

    // REPLACE deletes only the matching parent and cascades to its previous children.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParent(row: ScheduleWindowDbo): Long

    @Insert
    suspend fun insertTable(row: ScheduleTableDbo): Long

    @Insert
    suspend fun insertReservations(rows: List<ScheduleReservationDbo>)

    @Query("DELETE FROM table_schedule_windows")
    suspend fun deleteAll()

    @Transaction
    suspend fun replace(snapshot: ScheduleSnapshot) {
        val windowId = insertParent(snapshot.row)
        for (table in snapshot.tables) {
            val id = insertTable(table.row.copy(windowId = windowId))
            insertReservations(table.reservations.map { it.copy(tableRowId = id) })
        }
    }
}
