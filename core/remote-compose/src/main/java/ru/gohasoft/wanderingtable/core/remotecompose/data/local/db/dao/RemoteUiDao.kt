package ru.gohasoft.wanderingtable.core.remotecompose.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import ru.gohasoft.wanderingtable.core.remotecompose.data.local.dbo.RemoteUiDbo

private const val KEY = "accountId = :account AND documentId = :id AND language = :language AND dark = :dark"

@Dao
internal interface RemoteUiDao {
    @Query("SELECT * FROM remote_ui WHERE $KEY")
    suspend fun find(account: String, id: String, language: String, dark: Boolean): RemoteUiDbo?

    @Query("DELETE FROM remote_ui WHERE $KEY")
    suspend fun remove(account: String, id: String, language: String, dark: Boolean)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(row: RemoteUiDbo)

    // Bound the cache even when a feed supplies many different component IDs.
    @Query("DELETE FROM remote_ui WHERE rowid NOT IN (SELECT rowid FROM remote_ui ORDER BY rowid DESC LIMIT 32)")
    suspend fun trim()

    @Transaction
    suspend fun save(row: RemoteUiDbo) {
        insert(row)
        trim()
    }

    @Query("DELETE FROM remote_ui")
    suspend fun clear()
}
