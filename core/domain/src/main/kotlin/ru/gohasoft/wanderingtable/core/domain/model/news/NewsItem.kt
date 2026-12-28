package ru.gohasoft.wanderingtable.core.domain.model.news

import java.time.Instant

/** The optional cover URL changes when the image is replaced. */
data class NewsItem(
    val id: String,
    val title: String,
    val content: String,
    val createdAt: Instant,
    val ownerId: String,
    val imageUrl: String? = null,
    val cardDocumentId: String? = null,
    val detailDocumentId: String? = null,
)
