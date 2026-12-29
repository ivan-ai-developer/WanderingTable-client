package ru.gohasoft.wanderingtable.data.news.mapper

import java.time.Instant
import ru.gohasoft.wanderingtable.data.news.local.dbo.NewsItemDbo
import ru.gohasoft.wanderingtable.domain.news.model.NewsItem

internal fun List<NewsItem>.toNewsItemDbos(offset: Int = 0): List<NewsItemDbo> =
    mapIndexed { index, item -> item.toNewsItemDbo(offset + index) }

internal fun NewsItem.toNewsItemDbo(position: Int): NewsItemDbo = NewsItemDbo(
    id = id,
    title = title,
    content = content,
    createdAt = createdAt.toEpochMilli(),
    ownerId = ownerId,
    position = position,
    imageUrl = imageUrl,
    cardDocumentId = cardDocumentId,
    detailDocumentId = detailDocumentId,
)

internal fun List<NewsItemDbo>.toNewsItemsFromCache(): List<NewsItem> = map(NewsItemDbo::toNewsItem)

internal fun NewsItemDbo.toNewsItem(): NewsItem = NewsItem(
    id = id,
    title = title,
    content = content,
    createdAt = Instant.ofEpochMilli(createdAt),
    ownerId = ownerId,
    imageUrl = imageUrl,
    cardDocumentId = cardDocumentId,
    detailDocumentId = detailDocumentId,
)
