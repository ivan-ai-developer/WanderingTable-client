package ru.gohasoft.wanderingtable.data.user.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import ru.gohasoft.wanderingtable.data.user.local.dbo.CachedProfileDbo
import ru.gohasoft.wanderingtable.data.user.local.dbo.FavoriteGameDbo
import ru.gohasoft.wanderingtable.data.user.local.dbo.ProfileDbo
import ru.gohasoft.wanderingtable.data.user.local.dbo.ProfileRoleDbo

@Dao
internal interface ProfileDao {
    @Transaction
    @Query("SELECT * FROM profile LIMIT 1")
    fun observeProfile(): Flow<CachedProfileDbo?>

    @Insert
    suspend fun insertProfile(row: ProfileDbo)

    @Insert
    suspend fun insertRoles(rows: List<ProfileRoleDbo>)

    @Insert
    suspend fun insertFavorites(rows: List<FavoriteGameDbo>)

    @Query("DELETE FROM profile")
    suspend fun deleteAll()

    @Transaction
    suspend fun save(snapshot: CachedProfileDbo) {
        deleteAll()
        insertProfile(snapshot.profile)
        insertRoles(snapshot.roles)
        insertFavorites(snapshot.favoriteGames)
    }
}
