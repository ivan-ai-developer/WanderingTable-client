package ru.gohasoft.wanderingtable.data.game.local.table.dbo

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "table_schedule_windows",
    indices = [Index(value = ["startsAt", "endsAt"], unique = true)],
)
internal data class ScheduleWindowDbo(
    val startsAt: String,
    val endsAt: String,
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
)
