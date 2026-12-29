package ru.gohasoft.wanderingtable.data.news.mapper

import java.time.Instant
import java.time.format.DateTimeParseException
import kotlinx.serialization.SerializationException
import ru.gohasoft.wanderingtable.core.network.dto.PageDto
import ru.gohasoft.wanderingtable.data.news.remote.dto.NoteDto
import ru.gohasoft.wanderingtable.domain.news.model.NewsItem

internal fun PageDto<NoteDto>.toNewsItems(): List<NewsItem> = content.toNewsItems()

internal fun List<NoteDto>.toNewsItems(): List<NewsItem> = mapNotNull(NoteDto::toNewsItemOrNull)

internal fun NoteDto.toNewsItem(): NewsItem = toNewsItemOrNull() ?: unmappable("note", id)

internal fun NoteDto.toNewsItemOrNull(): NewsItem? {
    val created = instantOrNull(createdAt) ?: return null
    return NewsItem(
        id = id,
        title = title,
        content = content,
        createdAt = created,
        ownerId = ownerId,
        imageUrl = imageUrl,
        cardDocumentId = cardDocumentId,
        detailDocumentId = detailDocumentId,
    )
}

private fun instantOrNull(value: String): Instant? =
    try {
        Instant.parse(value)
    } catch (malformed: DateTimeParseException) {
        null
    }

private fun unmappable(what: String, id: String): Nothing =
    throw SerializationException("Unsupported $what from server: $id")
