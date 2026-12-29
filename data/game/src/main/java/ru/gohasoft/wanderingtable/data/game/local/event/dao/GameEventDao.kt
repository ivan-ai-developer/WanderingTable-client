package ru.gohasoft.wanderingtable.data.game.local.event.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import ru.gohasoft.wanderingtable.data.game.local.event.dbo.GameEventDbo
import ru.gohasoft.wanderingtable.data.game.local.event.dbo.GameEventScopeDbo

@Dao
internal interface GameEventDao {

    @Query(
        """
        select event.* from game_events as event
        join game_event_scopes as membership on membership.eventId = event.id
        where membership.scope = :scope
        order by membership.position, event.createdAt desc, event.id
        """
    )
    fun observeEvents(scope: String): Flow<List<GameEventDbo>>

    @Query("select id from game_events where status in ('CANCELLED', 'FINISHED')")
    suspend fun closedIds(): List<String>

    @Query("select id from game_events where status = 'IN_PROGRESS'")
    suspend fun runningIds(): List<String>

    @Update
    suspend fun updateEvent(event: GameEventDbo)

    @Upsert
    suspend fun upsertEvents(events: List<GameEventDbo>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemberships(memberships: List<GameEventScopeDbo>)

    @Query("select eventId from game_event_scopes where scope = :scope")
    suspend fun getEventIds(scope: String): List<String>

    @Query("delete from game_event_scopes where scope = :scope and eventId in (:knownIds)")
    suspend fun deleteMemberships(scope: String, knownIds: List<String>)

    @Query("delete from game_events where id not in (select eventId from game_event_scopes)")
    suspend fun deleteUnreferencedEvents()

    @Query("delete from game_events")
    suspend fun deleteAll()

    /** Replace memberships known at fetch start, preserving any added during the request. */
    @Transaction
    suspend fun replaceScope(scope: String, events: List<GameEventDbo>, knownIds: List<String>) {
        deleteMemberships(scope, knownIds)
        // A schedule requested before a status change can arrive after it.
        val closed = closedIds().toSet()
        val running = runningIds().toSet()
        upsertEvents(events.filterNot {
            it.id in closed || (it.status == "PLANNED" && it.id in running)
        })
        insertMemberships(events.mapIndexed { position, event ->
            GameEventScopeDbo(scope, event.id, position)
        })
        deleteUnreferencedEvents()
    }

    @Transaction
    suspend fun insertCreatedEvent(event: GameEventDbo, scopes: List<String>) {
        upsertEvents(listOf(event))
        insertMemberships(scopes.map { GameEventScopeDbo(it, event.id, position = -1) })
    }
}
