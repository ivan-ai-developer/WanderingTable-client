package ru.gohasoft.wanderingtable.core.deeplink

import java.util.UUID

/** Stable internal destinations shared by producers independently of Android screens. */
sealed interface DeepLink {
    data class News(val newsId: String) : DeepLink {
        init { require(isLinkId(newsId)) }
    }

    data class Event(val eventId: String) : DeepLink {
        init { require(isLinkId(eventId)) }
    }
}

private val idPattern = Regex("[A-Za-z0-9_-]{1,128}")

fun isLinkId(value: String): Boolean = idPattern.matches(value)

/** Only explicitly supported destinations with one opaque path segment are accepted. */
object DeepLinkCodec {
    fun encode(link: DeepLink): String = when (link) {
        is DeepLink.News -> "wanderingtable://news/${link.newsId}"
        is DeepLink.Event -> "wanderingtable://events/${link.eventId}"
    }

    fun decode(value: String?): DeepLink? {
        val id = value?.substringAfterLast('/')?.takeIf(::isLinkId) ?: return null
        return when (value.substringBeforeLast('/')) {
            "wanderingtable://news" -> DeepLink.News(id)
            "wanderingtable://events" -> DeepLink.Event(id)
            else -> null
        }
    }
}

/** A source can carry its own acknowledgement metadata without exposing it to handlers. */
interface DeepLinkRequest {
    val requestId: String
    val deepLink: DeepLink?

    data class Direct(
        override val deepLink: DeepLink,
        override val requestId: String = UUID.randomUUID().toString(),
    ) : DeepLinkRequest
}
