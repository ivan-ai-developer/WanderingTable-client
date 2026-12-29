package ru.gohasoft.wanderingtable.data.news.remote.dto

import kotlinx.serialization.Serializable

/** A club news post — `GET /notes`. */
@Serializable
internal data class NoteDto(
    val id: String,
    val title: String,
    val content: String = "",
    val createdAt: String,
    val ownerId: String,
    val imageUrl: String? = null,
    val cardDocumentId: String? = null,
    val detailDocumentId: String? = null,
)
