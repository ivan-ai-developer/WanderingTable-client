package ru.gohasoft.wanderingtable.data.notification.local

import androidx.room.Database
import androidx.room.RoomDatabase
import ru.gohasoft.wanderingtable.data.notification.local.dbo.NotificationDbo

@Database(entities = [NotificationDbo::class], version = 1, exportSchema = true)
internal abstract class NotificationDatabase : RoomDatabase() {
    abstract fun notifications(): NotificationDao
}
