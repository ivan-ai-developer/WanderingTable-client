package ru.gohasoft.wanderingtable.core.remotecompose.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import ru.gohasoft.wanderingtable.core.remotecompose.data.local.db.dao.RemoteUiDao
import ru.gohasoft.wanderingtable.core.remotecompose.data.local.dbo.RemoteUiDbo

@Database(entities = [RemoteUiDbo::class], version = 1, exportSchema = false)
internal abstract class RemoteUiDatabase : RoomDatabase() {
    abstract fun remoteUiDao(): RemoteUiDao

    companion object {
        const val NAME = "remote-ui.db"
    }
}
