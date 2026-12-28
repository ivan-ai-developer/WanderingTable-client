package ru.gohasoft.wanderingtable.remoteui.prototype

import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteDocument
import ru.gohasoft.wanderingtable.remoteui.content.captureSupport
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteActionHandler
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteUiPlayer
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableDarkColorScheme
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableLightColorScheme
import ru.gohasoft.wanderingtable.remoteui.content.R
import ru.gohasoft.wanderingtable.remoteui.content.SUPPORT_PHONE

/** Compare at the v1 reference scale, then exercise the host's own text scale and dial policy. */
class SupportPlayerTest {
    @get:Rule val compose = createComposeRule()

    @Test fun englishLight() = compare("en", false, "en-light")
    @Test fun englishDark() = compare("en", true, "en")
    @Test fun russianLight() = compare("ru", false, "ru")
    @Test fun russianDark() = compare("ru", true, "ru-dark")

    private fun compare(language: String, dark: Boolean, reference: String) {
        val theme = if (dark) "dark" else "light"
        val key = "$language-$theme"
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val context = app.createConfigurationContext(Configuration(app.resources.configuration).apply {
            setLocale(Locale.forLanguageTag(language))
            uiMode = if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        })
        fun read(path: String) = requireNotNull(RemoteDocument.decode(app.assets.open(path).use { it.readBytes() }))
        val original = read("v1/support-$reference.rc")
        val path = "support-$key.rc"
        val document = mutableStateOf(original)
        val fontScale = mutableStateOf<Float?>(1f)
        val enabled = mutableStateOf(true)
        val calls = mutableListOf<String>()
        val colors = if (dark) WanderingTableDarkColorScheme else WanderingTableLightColorScheme
        compose.setContent {
            Box(Modifier.width(304.dp).verticalScroll(rememberScrollState())) {
                Box(Modifier.fillMaxWidth().background(colors.background).testTag("support")) {
                    val host = LocalDensity.current
                    val density = fontScale.value?.let { Density(host.density, it) } ?: host
                    CompositionLocalProvider(LocalDensity provides density) {
                        RemoteUiPlayer(
                            document.value, Modifier.fillMaxWidth(),
                            actionHandler = if (enabled.value) RemoteActionHandler { calls.add(it.metadata) } else null,
                        )
                    }
                }
            }
        }
        val legacyPhone = "+1 202 555 0142"
        fun snapshot(phone: String): Bitmap {
            compose.onNodeWithContentDescription(context.getString(R.string.support_image)).assertIsDisplayed()
            compose.onNodeWithText(context.getString(R.string.support_heading)).assertIsDisplayed()
            compose.onNodeWithText(context.getString(R.string.support_description, phone))
                .assertIsDisplayed()
            return compose.onNodeWithTag("support").captureToImage().asAndroidBitmap()
        }
        fun render(scale: Float?, legacy: Boolean = false): Bitmap {
            val exported = if (legacy) {
                val bytes = kotlinx.coroutines.runBlocking { captureSupport(context, dark, legacyPhone) }
                requireNotNull(RemoteDocument.decode(bytes))
            } else read(path)
            compose.runOnIdle {
                fontScale.value = scale
                document.value = exported
            }
            return snapshot(if (legacy) legacyPhone else SUPPORT_PHONE)
        }
        // v1 stores fixed sizes. Remote Compose emits expressions using the player's font scale.
        val before = snapshot(legacyPhone)
        val after = render(1f, legacy = true)
        val normal = render(1f)
        val smaller = render(0.9f)
        assertTrue("$key should follow font scale", smaller.height < normal.height)
        val actual = render(null)
        val button = compose.onNodeWithText(context.getString(R.string.support_call))
        button.performScrollTo().assertIsDisplayed().assertHasClickAction().performClick()
        compose.runOnIdle {
            assertEquals(listOf(SUPPORT_PHONE.replace(" ", "")), calls)
            enabled.value = false
        }
        button.performClick()
        compose.runOnIdle { assertEquals(listOf(SUPPORT_PHONE.replace(" ", "")), calls) }
        assertEquals("$key width", before.width, after.width)
        assertEquals("$key height", before.height, after.height)
        fun Bitmap.pixels() = IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }
        val a = before.pixels()
        val b = after.pixels()
        val different = a.indices.count { a[it] != b[it] }
        // Android PNG re-encoding may round partially transparent edge pixels.
        android.util.Log.i(
            "SupportCompare",
            "$key ${after.width}x${after.height} diff=$different/${a.size} small=${smaller.height} host=${actual.height}",
        )
        assertTrue("$key changed $different of ${a.size} pixels", different * 100 < a.size)
    }
}
