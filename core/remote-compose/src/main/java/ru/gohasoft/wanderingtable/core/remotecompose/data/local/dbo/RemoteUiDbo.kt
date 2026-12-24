package ru.gohasoft.wanderingtable.core.remotecompose.data.local.dbo

import androidx.room.Entity

/** One last-known-good payload per variant. Replacing it changes the ETag and bytes together. */
@Entity(
    tableName = "remote_ui",
    primaryKeys = ["accountId", "documentId", "language", "dark"],
)
internal data class RemoteUiDbo(
    val accountId: String,
    val documentId: String,
    val language: String,
    val dark: Boolean,
    val etag: String?,
    val bytes: ByteArray,
)
