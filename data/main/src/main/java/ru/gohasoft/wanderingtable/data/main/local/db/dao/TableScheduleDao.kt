package ru.gohasoft.wanderingtable.data.main.local.db.dao

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "table_schedules")
internal data class TableScheduleDbo(@PrimaryKey val scope: String, val payload: String)

@Dao
internal interface TableScheduleDao {
    @Query("SELECT payload FROM table_schedules WHERE scope = :scope")
    fun observe(scope: String): Flow<String?>

    @Upsert
    suspend fun save(schedule: TableScheduleDbo)

    @Query("DELETE FROM table_schedules")
    suspend fun deleteAll()
}
