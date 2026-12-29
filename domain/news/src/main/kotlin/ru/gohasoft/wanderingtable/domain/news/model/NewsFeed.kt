package ru.gohasoft.wanderingtable.domain.news.model

/** All posts loaded so far and the next zero-based server page, if any. */
data class NewsFeed(
    val items: List<NewsItem>,
    val nextPage: Int?,
)
