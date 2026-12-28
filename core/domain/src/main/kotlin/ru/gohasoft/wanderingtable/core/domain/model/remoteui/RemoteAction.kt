package ru.gohasoft.wanderingtable.core.domain.model.remoteui

import ru.gohasoft.wanderingtable.core.deeplink.DeepLink
import ru.gohasoft.wanderingtable.core.deeplink.DeepLinkCodec

/** Wire IDs are stable across app and document releases. Never interpret metadata as an Intent. */
sealed class RemoteAction(val id: Int, val metadata: String) {
    data class Dial(val number: String) : RemoteAction(DIAL, number) {
        init { require(isRemoteDialNumber(number)) }
    }

    data class OpenUrl(val url: String) : RemoteAction(OPEN_URL, url) {
        init { require(isRemoteUrl(url)) }
    }

    data class Navigate(val deepLink: DeepLink) : RemoteAction(NAVIGATE, DeepLinkCodec.encode(deepLink))

    companion object {
        private const val DIAL = 1
        private const val OPEN_URL = 2
        private const val NAVIGATE = 3

        fun decode(id: Int, metadata: String?): RemoteAction? {
            if (metadata == null) return null
            return when (id) {
                DIAL -> metadata.takeIf(::isRemoteDialNumber)?.let(::Dial)
                OPEN_URL -> metadata.takeIf(::isRemoteUrl)?.let(::OpenUrl)
                NAVIGATE -> DeepLinkCodec.decode(metadata)?.let(::Navigate)
                else -> null
            }
        }
    }
}

private val internationalNumber = Regex("""\+[1-9][0-9]{6,14}""")

fun isRemoteDialNumber(number: String): Boolean = internationalNumber.matches(number)

fun isRemoteUrl(value: String): Boolean {
    if (value.length !in 9..2048 || value.any { it !in '!'..'~' || it == '\\' }) return false
    val uri = try {
        java.net.URI(value)
    } catch (_: java.net.URISyntaxException) {
        return false
    }
    val host = uri.host ?: return false
    return uri.scheme == "https" && uri.rawUserInfo == null &&
        (uri.rawAuthority == host || uri.rawAuthority == "$host:443")
}
