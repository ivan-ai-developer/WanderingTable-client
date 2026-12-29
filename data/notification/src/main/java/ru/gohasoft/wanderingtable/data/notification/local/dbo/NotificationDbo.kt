package ru.gohasoft.wanderingtable.data.notification.local.dbo

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** One stored feed entry. [type] keeps the raw name so an unknown push kind is not lost on write. */
@Entity(tableName = "notifications", indices = [Index(value = ["id"], unique = true)])
internal data class NotificationDbo(
    val id: String,
    val title: String,
    val message: String,
    val createdAtEpochMillis: Long,
    val isRead: Boolean,
    val type: String,
    @PrimaryKey(autoGenerate = true) val arrival: Long = 0,
    val deepLink: String? = null,
)
