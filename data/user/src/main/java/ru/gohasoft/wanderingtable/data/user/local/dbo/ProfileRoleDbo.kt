package ru.gohasoft.wanderingtable.data.user.local.dbo

import androidx.room.Entity
import androidx.room.ForeignKey

@Entity(
    tableName = "profile_roles",
    primaryKeys = ["userId", "role"],
    foreignKeys = [ForeignKey(
        entity = ProfileDbo::class,
        parentColumns = ["userId"],
        childColumns = ["userId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
internal data class ProfileRoleDbo(
    val userId: String,
    val role: String,
    val position: Int,
)
