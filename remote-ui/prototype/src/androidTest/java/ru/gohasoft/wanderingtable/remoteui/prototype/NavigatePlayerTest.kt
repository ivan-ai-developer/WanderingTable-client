package ru.gohasoft.wanderingtable.remoteui.prototype

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import ru.gohasoft.wanderingtable.core.deeplink.DeepLink
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteDocument
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteUiPlayer
import ru.gohasoft.wanderingtable.core.remotecompose.rememberRemoteActionHandler

class NavigatePlayerTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun exportedButtonsDispatchInternalLinks() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val document = requireNotNull(RemoteDocument.decode(app.assets.open("navigate.rc").use { it.readBytes() }))
        val links = mutableListOf<DeepLink>()
        compose.setContent {
            RemoteUiPlayer(document, actionHandler = rememberRemoteActionHandler { links.add(it) })
        }
        compose.onNodeWithText("News").performClick()
        compose.onNodeWithText("Event").performClick()
        compose.runOnIdle {
            assertEquals(listOf(DeepLink.News("n1"), DeepLink.Event("e2")), links)
        }
    }
}
