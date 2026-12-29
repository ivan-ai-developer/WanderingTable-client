package ru.gohasoft.wanderingtable.data.user.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import ru.gohasoft.wanderingtable.data.user.local.db.dao.ProfileDao
import ru.gohasoft.wanderingtable.data.user.local.dbo.FavoriteGameDbo
import ru.gohasoft.wanderingtable.data.user.local.dbo.ProfileDbo
import ru.gohasoft.wanderingtable.data.user.local.dbo.ProfileRoleDbo

@Database(
    entities = [
        ProfileDbo::class,
        ProfileRoleDbo::class,
        FavoriteGameDbo::class,
    ],
    version = 1,
    exportSchema = true,
)
internal abstract class UserDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao

    companion object {
        const val NAME = "user.db"
    }
}
