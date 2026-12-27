package ru.gohasoft.wanderingtable.remoteui.desktop

import java.util.UUID
import javax.swing.SwingUtilities
import org.junit.Assert.*
import org.junit.Test

class LoginPanelTest {
    @Test
    fun passwordIsMaskedAndInputIsClearedForBothChoices() {
        SwingUtilities.invokeAndWait {
            val form = LoginPanel("http://127.0.0.1/", "example")
            for (submit in listOf(false, true)) {
                val value = UUID.randomUUID().toString()
                val credentials = form.read {
                    assertTrue(it.password.echoCharIsSet())
                    it.email.text = "test@example.invalid"
                    it.password.text = value
                    submit
                }
                assertEquals(0, form.password.document.length)
                if (submit) {
                    assertEquals("test@example.invalid", credentials?.email)
                    assertTrue(value.toCharArray().contentEquals(credentials?.password))
                    credentials?.password?.fill('\u0000')
                } else assertNull(credentials)
            }
        }
    }
}
