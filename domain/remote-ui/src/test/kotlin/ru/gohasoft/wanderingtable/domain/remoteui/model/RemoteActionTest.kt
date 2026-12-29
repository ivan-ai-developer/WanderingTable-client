package ru.gohasoft.wanderingtable.domain.remoteui.model

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import org.junit.jupiter.api.Test
import ru.gohasoft.wanderingtable.core.deeplink.DeepLink

class RemoteActionTest {
    @Test
    fun metadataRoundTripsWithoutAnAndroidHost() {
        val actions = listOf(
            RemoteAction.Dial("+12025550142"),
            RemoteAction.OpenUrl("https://example.org/club"),
            RemoteAction.Navigate(DeepLink.Event("e1")),
        )
        actions.forEach { action ->
            assertThat(RemoteAction.decode(action.id, action.metadata)).isEqualTo(action)
        }
        assertThat(RemoteAction.decode(0, actions.first().metadata)).isNull()
    }
}
