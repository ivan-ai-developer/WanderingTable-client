package ru.gohasoft.wanderingtable.core.remotecompose

import assertk.assertThat
import assertk.assertions.isEqualTo
import org.junit.jupiter.api.Test

class RemoteUiActionsTest {
    @Test
    fun `only the opted in host can receive a plain international number`() {
        val calls = mutableListOf<String>()
        val phone = "+12025550142"
        dispatchRemoteAction(1, phone, null)
        dispatchRemoteAction(2, phone, calls::add)
        listOf(null, "tel:$phone", "intent://dial", "*123#", "+01234567", "+123", "$phone\n",
            "+1234567890123456", "$phone;123").forEach { dispatchRemoteAction(1, it, calls::add) }
        dispatchRemoteAction(1, phone, calls::add)
        assertThat(calls).isEqualTo(listOf(phone))
    }
}
