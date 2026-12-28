package ru.gohasoft.wanderingtable.core.remotecompose

import assertk.assertThat
import assertk.assertions.isEqualTo
import org.junit.jupiter.api.Test
import ru.gohasoft.wanderingtable.core.domain.model.remoteui.RemoteAction

class RemoteUiActionsTest {
    @Test
    fun `only the opted in host can receive a plain international number`() {
        val calls = mutableListOf<String>()
        val handler = RemoteActionHandler { calls.add(it.metadata) }
        val phone = "+12025550142"
        dispatchRemoteAction(1, phone, null)
        dispatchRemoteAction(2, phone, handler)
        listOf(null, "tel:$phone", "intent://dial", "*123#", "+01234567", "+123", "$phone\n",
            "+1234567890123456", "$phone;123").forEach { dispatchRemoteAction(1, it, handler) }
        dispatchRemoteAction(1, phone, handler)
        assertThat(calls).isEqualTo(listOf(phone))
    }

    @Test
    fun `only validated HTTPS links reach the host`() {
        val actions = mutableListOf<RemoteAction>()
        val handler = RemoteActionHandler { actions.add(it) }
        val url = "https://example.org/club?a=1#rules"
        dispatchRemoteAction(2, url, null)
        dispatchRemoteAction(42, url, handler)
        for (invalid in listOf(null, "intent://x", "file:///test", "javascript:a", "http://example.org",
            "https://a@b", "https://a\\@b", "https://a:444/", "https:///x", "$url\n", "https://a/" + "a".repeat(2048))) {
            dispatchRemoteAction(2, invalid, handler)
        }
        dispatchRemoteAction(2, url, handler)
        assertThat(actions).isEqualTo(listOf(RemoteAction.OpenUrl(url)))
    }
}
