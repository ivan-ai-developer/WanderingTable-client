package ru.gohasoft.wanderingtable.data.game.local.table.dbo

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "schedule_tables",
    foreignKeys = [ForeignKey(
        entity = ScheduleWindowDbo::class,
        parentColumns = ["rowId"],
        childColumns = ["windowId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index(value = ["windowId", "position"], unique = true)],
)
internal data class ScheduleTableDbo(
    val windowId: Long,
    val position: Int,
    val id: String,
    val name: String,
    val description: String,
    val canDelete: Boolean,
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
)
