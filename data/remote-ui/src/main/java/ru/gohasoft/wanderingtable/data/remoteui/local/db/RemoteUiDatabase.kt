package ru.gohasoft.wanderingtable.data.remoteui.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import ru.gohasoft.wanderingtable.data.remoteui.local.db.dao.RemoteUiDao
import ru.gohasoft.wanderingtable.data.remoteui.local.dbo.RemoteUiDbo

@Database(entities = [RemoteUiDbo::class], version = 1, exportSchema = true)
internal abstract class RemoteUiDatabase : RoomDatabase() {
    abstract fun remoteUiDao(): RemoteUiDao

    companion object {
        const val NAME = "remote-ui.db"
    }
}
