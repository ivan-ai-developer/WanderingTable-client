package ru.gohasoft.wanderingtable.feature.main.model

import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource

/** A club news post as the feed and the detail screen render it. */
internal data class NewsItemUi(
    val id: String,
    val title: String,
    val excerpt: String,
    val content: String,
    val dateLabel: String,
    /** "by you" or the generic club byline — `ownerId` cannot be resolved to a name. */
    val byline: TextResource,
    val imageUrl: String? = null,
    val cardDocumentId: String? = null,
    val detailDocumentId: String? = null,
)
