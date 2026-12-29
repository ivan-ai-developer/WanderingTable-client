package ru.gohasoft.wanderingtable.data.game.local.history.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import ru.gohasoft.wanderingtable.data.game.local.history.dbo.HistoryEntryDbo
import ru.gohasoft.wanderingtable.data.game.local.history.dbo.HistoryMemberDbo
import ru.gohasoft.wanderingtable.data.game.local.history.dbo.HistoryPageDbo
import ru.gohasoft.wanderingtable.data.game.local.history.dbo.HistoryPlayerDbo
import ru.gohasoft.wanderingtable.data.game.local.history.dbo.HistoryReservationDbo
import ru.gohasoft.wanderingtable.data.game.local.history.dbo.HistorySnapshot
import ru.gohasoft.wanderingtable.data.game.local.history.dbo.HistoryTableDbo

@Dao
internal interface HistoryDao {
    @Transaction
    @Query("SELECT * FROM history_pages WHERE userId = :userId AND page = :page")
    fun observe(userId: String, page: Int): Flow<HistorySnapshot?>

    // REPLACE deletes only the matching parent and cascades to its previous children.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParent(row: HistoryPageDbo): Long

    @Insert
    suspend fun insertTable(row: HistoryTableDbo): Long

    @Insert
    suspend fun insertReservations(rows: List<HistoryReservationDbo>)

    @Query("DELETE FROM history_pages")
    suspend fun deleteAll()

    @Insert
    suspend fun insertEntry(row: HistoryEntryDbo): Long

    @Insert
    suspend fun insertMembers(rows: List<HistoryMemberDbo>)

    @Insert
    suspend fun insertPlayers(rows: List<HistoryPlayerDbo>)

    @Transaction
    suspend fun replace(snapshot: HistorySnapshot) {
        val pageId = insertParent(snapshot.row)
        for (entry in snapshot.entries) {
            val entryId = insertEntry(entry.row.copy(pageId = pageId))
            insertPlayers(entry.players.map { it.copy(entryId = entryId) })
            insertMembers(entry.members.map { it.copy(entryId = entryId) })
            for (table in entry.tables) {
                val id = insertTable(table.row.copy(entryId = entryId))
                insertReservations(table.reservations.map { it.copy(tableRowId = id) })
            }
        }
    }
}
