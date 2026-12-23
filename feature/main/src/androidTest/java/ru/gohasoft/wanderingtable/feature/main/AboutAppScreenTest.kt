package ru.gohasoft.wanderingtable.feature.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableTheme
import ru.gohasoft.wanderingtable.feature.main.screen.about.AboutAppContent
import ru.gohasoft.wanderingtable.feature.main.screen.about.AboutAppEvent
import ru.gohasoft.wanderingtable.feature.main.screen.about.AboutAppState

class AboutAppScreenTest {
    @get:Rule val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun iconVersionAndDescriptionAreCenteredInOrder() {
        var event: AboutAppEvent? = null
        compose.setContent {
            WanderingTableTheme {
                AboutAppContent(AboutAppState("0.0.1")) { event = it }
            }
        }

        compose.onNodeWithText(context.getString(R.string.about_app_title)).assertIsDisplayed()
        val viewport = compose.onNode(hasScrollAction()).fetchSemanticsNode().boundsInRoot
        val icon = compose.onNodeWithContentDescription(context.getString(R.string.about_app_icon))
            .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val version = compose.onNodeWithText(context.getString(R.string.about_app_version, "0.0.1"))
            .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val description = compose.onNodeWithText(context.getString(R.string.about_app_description))
            .assertIsDisplayed().fetchSemanticsNode().boundsInRoot

        assertTrue(icon.bottom < version.top)
        assertTrue(version.bottom < description.top)
        assertEquals(viewport.center.y, (icon.top + description.bottom) / 2f, 1f)
        assertEquals(viewport.center.x, icon.center.x, 1f)
        assertEquals(icon.center.x, version.center.x, 1f)
        assertEquals(icon.center.x, description.center.x, 1f)
        compose.onNodeWithContentDescription(context.getString(R.string.main_action_back)).performClick()
        compose.runOnIdle { assertEquals(AboutAppEvent.OnBackClick, event) }
    }

    @Test
    fun descriptionCanBeReachedOnShortScreens() {
        compose.setContent {
            WanderingTableTheme(darkTheme = true) {
                Box(Modifier.height(260.dp)) {
                    AboutAppContent(AboutAppState("0.0.1")) {}
                }
            }
        }

        compose.onNodeWithText(context.getString(R.string.about_app_description))
            .performScrollTo().assertIsDisplayed()
    }
}
