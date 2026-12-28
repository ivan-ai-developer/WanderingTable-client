package ru.gohasoft.wanderingtable.feature.main

import android.content.ActivityNotFoundException
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteDocument
import ru.gohasoft.wanderingtable.core.domain.model.remoteui.RemoteAction
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteActionHandler
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteUiPlayer
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableTheme
import ru.gohasoft.wanderingtable.feature.main.screen.support.SupportContent
import ru.gohasoft.wanderingtable.feature.main.screen.support.SupportEvent
import ru.gohasoft.wanderingtable.feature.main.screen.support.SupportState
import ru.gohasoft.wanderingtable.core.remotecompose.openRemoteAction

class SupportScreenTest {
    @get:Rule val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private fun serverPage(variant: String): SupportState.Ready {
        val assets = InstrumentationRegistry.getInstrumentation().context.assets
        val bytes = assets.open("support-$variant.rc").use { it.readBytes() }
        return SupportState.Ready(requireNotNull(RemoteDocument.decode(bytes)))
    }

    @Test
    fun remoteDocumentDisplaysImageAndTextAndDispatchesOneCallAction() {
        val events = mutableListOf<SupportEvent>()
        val state = serverPage("ru")
        compose.setContent {
            WanderingTableTheme(darkTheme = false) {
                SupportContent(state) { events.add(it) }
            }
        }
        val image = compose.onNodeWithContentDescription("Игральный кубик в наушниках с микрофоном")
            .assertIsDisplayed().captureToImage().asAndroidBitmap()
        // Check the rendered bitmap, since accessibility text alone also passes for an empty image.
        val pixels = IntArray(image.width * image.height)
        image.getPixels(pixels, 0, image.width, 0, 0, image.width, image.height)
        assertTrue(pixels.any { it == 0xFFFFBD54.toInt() })
        if (InstrumentationRegistry.getArguments().getString("savePreview") == "true") {
            val screen = compose.onRoot().captureToImage().asAndroidBitmap()
            context.cacheDir.resolve("support.png").outputStream().use {
                screen.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }
        compose.onNodeWithText("Чем можем помочь?").assertIsDisplayed()
        compose.onNode(hasText("+1 202 555 0142", substring = true))
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Позвонить в клуб")
            .performScrollTo().assertIsDisplayed().assertHasClickAction().performClick()
        compose.onNodeWithContentDescription(context.getString(R.string.main_action_back)).performClick()
        compose.runOnIdle {
            assertEquals(listOf(SupportEvent.OnCallClick("+12025550142"), SupportEvent.OnBackClick), events)
        }
    }

    @Test
    fun russianDarkDocumentUsesDarkPaletteAndDialsClubNumber() {
        checkVariant("ru-dark", true, "Чем можем помочь?", "Позвонить в клуб")
    }

    @Test
    fun englishLightDocumentUsesLightPaletteAndDialsClubNumber() {
        checkVariant("en-light", false, "How can we help?", "Call the club")
    }

    private fun checkVariant(variant: String, dark: Boolean, heading: String, button: String) {
        val state = serverPage(variant)
        val events = mutableListOf<SupportEvent>()
        compose.setContent {
            WanderingTableTheme(darkTheme = dark) {
                SupportContent(state) { events.add(it) }
            }
        }
        val title = compose.onNodeWithText(heading)
            .performScrollTo().assertIsDisplayed().captureToImage().asAndroidBitmap()
        val pixels = IntArray(title.width * title.height)
        title.getPixels(pixels, 0, title.width, 0, 0, title.width, title.height)
        val ink = if (dark) 0xFFF5F2FF.toInt() else 0xFF1B1830.toInt()
        assertTrue("Heading color in $variant", pixels.any { it == ink })
        compose.onNodeWithText(button)
            .performScrollTo().assertIsDisplayed().assertHasClickAction().performClick()
        compose.runOnIdle {
            assertEquals(listOf(SupportEvent.OnCallClick("+12025550142")), events)
        }
    }

    @Test
    fun callButtonRemainsReachableOnShortScreens() {
        val state = serverPage("en")
        compose.setContent {
            WanderingTableTheme(darkTheme = true) {
                Box(Modifier.height(280.dp)) {
                    SupportContent(state) {}
                }
            }
        }
        compose.onNodeWithText("Call the club")
            .performScrollTo().assertIsDisplayed().assertHasClickAction()
    }

    @Test
    fun sameHostSwitchesVariantsAndCanDisableActions() {
        val russian = serverPage("ru").document
        val english = serverPage("en").document
        val dark = mutableStateOf(false)
        val enabled = mutableStateOf(true)
        val calls = mutableListOf<String>()
        compose.setContent {
            WanderingTableTheme(darkTheme = dark.value) {
                RemoteUiPlayer(
                    document = if (dark.value) english else russian,
                    actionHandler = if (enabled.value) RemoteActionHandler { calls.add(it.metadata) } else null,
                )
            }
        }
        compose.onNodeWithText("Чем можем помочь?").assertIsDisplayed()
        compose.runOnIdle { dark.value = true }
        compose.onNodeWithText("Чем можем помочь?").assertDoesNotExist()
        compose.onNodeWithText("How can we help?").assertIsDisplayed()
        compose.onNodeWithText("Call the club").performClick()
        compose.runOnIdle { enabled.value = false }
        compose.onNodeWithText("Call the club").performClick()
        compose.runOnIdle { assertEquals(listOf("+12025550142"), calls) }
    }

    @Test
    fun cachedDocumentOffersRetryWithoutHidingThePage() {
        val events = mutableListOf<SupportEvent>()
        val state = serverPage("en").copy(refreshFailed = true)
        compose.setContent {
            WanderingTableTheme { SupportContent(state) { events.add(it) } }
        }
        compose.onNodeWithText(context.getString(R.string.support_cached)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.main_action_retry)).performClick()
        compose.onNodeWithText("How can we help?").performScrollTo().assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf(SupportEvent.OnRetryClick), events) }
    }

    @Test
    fun opensPhoneAppWithoutPlacingACallAndHandlesMissingDialer() {
        var request: Intent? = null
        val phone = object : ContextWrapper(context) {
            override fun startActivity(intent: Intent) {
                request = intent
            }
        }
        val number = "+12025550142"
        assertEquals(null, request)
        assertTrue(phone.openRemoteAction(RemoteAction.Dial(number)))
        assertEquals(Intent.ACTION_DIAL, request?.action)
        assertEquals("tel", request?.data?.scheme)
        assertEquals(number, request?.data?.schemeSpecificPart)

        val link = RemoteAction.OpenUrl("https://example.org/news?id=1")
        assertTrue(phone.openRemoteAction(link))
        assertEquals(Intent.ACTION_VIEW, request?.action)
        assertEquals(link.url, request?.dataString)
        assertTrue(request?.hasCategory(Intent.CATEGORY_BROWSABLE) == true)

        val tablet = object : ContextWrapper(context) {
            override fun startActivity(intent: Intent) = throw ActivityNotFoundException()
        }
        assertFalse(tablet.openRemoteAction(RemoteAction.Dial(number)))
        assertFalse(tablet.openRemoteAction(link))
    }

}
