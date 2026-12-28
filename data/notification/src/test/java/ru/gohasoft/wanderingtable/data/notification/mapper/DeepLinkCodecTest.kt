package ru.gohasoft.wanderingtable.data.notification.mapper

import ru.gohasoft.wanderingtable.core.deeplink.DeepLink
import ru.gohasoft.wanderingtable.core.deeplink.DeepLinkCodec

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import org.junit.jupiter.api.Test

class DeepLinkCodecTest {
    @Test
    fun `supported links round trip`() {
        for (link in listOf(DeepLink.News("n1"), DeepLink.Event("event-42"))) {
            assertThat(DeepLinkCodec.decode(DeepLinkCodec.encode(link))).isEqualTo(link)
        }
    }

    @Test
    fun `unknown routes and non canonical ids are rejected`() {
        listOf(null, "https://news/123", "wanderingtable://users/1", "wanderingtable://news/",
            "wanderingtable://events/../1", "wanderingtable://news/a%2Fb", "wanderingtable://events/1?q",
            "wanderingtable://news/1#fragment").forEach {
            assertThat(DeepLinkCodec.decode(it)).isNull()
        }
    }
}
