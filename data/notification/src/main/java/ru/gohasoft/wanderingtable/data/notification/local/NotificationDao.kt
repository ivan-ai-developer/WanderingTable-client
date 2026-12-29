package ru.gohasoft.wanderingtable.data.notification.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import ru.gohasoft.wanderingtable.data.notification.local.dbo.NotificationDbo

@Dao
internal interface NotificationDao {
    @Query("SELECT * FROM notifications ORDER BY arrival DESC")
    fun observe(): Flow<List<NotificationDbo>>

    // Replacing a duplicate ID allocates a new arrival even when the push timestamp is old.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(row: NotificationDbo)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markAsRead(id: String)

    @Query("DELETE FROM notifications")
    suspend fun clear()
}
