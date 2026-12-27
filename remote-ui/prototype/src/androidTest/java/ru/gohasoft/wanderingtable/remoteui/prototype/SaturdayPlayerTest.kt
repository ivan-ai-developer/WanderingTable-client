package ru.gohasoft.wanderingtable.remoteui.prototype

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Rect
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.remote.tooling.preview.RemoteDocumentPreview
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteDocument
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteUiPlayer
import ru.gohasoft.wanderingtable.core.uikit.theme.Purple900
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableDarkColorScheme
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableLightColorScheme
import ru.gohasoft.wanderingtable.remoteui.authoring.captureNews
import ru.gohasoft.wanderingtable.remoteui.content.R
import ru.gohasoft.wanderingtable.remoteui.content.illustratedSaturday
import ru.gohasoft.wanderingtable.remoteui.content.saturdayCard

class SaturdayPlayerTest {
    @get:Rule val compose = createComposeRule()

    private val app = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun englishLight() = compare("en", dark = false)
    @Test fun englishDark() = compare("en", dark = true)
    @Test fun russianLight() = compare("ru", dark = false)
    @Test fun russianDark() = compare("ru", dark = true)
    @Test fun image() = compare("ru", dark = false, illustrated = true)

    private fun compare(language: String, dark: Boolean, illustrated: Boolean = false) {
        val theme = if (dark) "dark" else "light"
        val name = if (illustrated) "illustrated" else "card-$language-$theme"
        val colors = if (dark) WanderingTableDarkColorScheme else WanderingTableLightColorScheme
        val context = app.createConfigurationContext(Configuration(app.resources.configuration).apply {
            setLocale(Locale.forLanguageTag(language))
            uiMode = if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        })
        val bytes = read(name)
        val news = if (illustrated) illustratedSaturday else saturdayCard
        val preview = runBlocking { captureNews(context, news, dark) }
        // Bitmap encoders can vary between Android versions. Compare pixels for the logo.
        if (!illustrated) assertArrayEquals(name, bytes, preview)
        val document = requireNotNull(RemoteDocument.decode(bytes))
        val showPreview = mutableStateOf(false)
        compose.setContent {
            Box(Modifier.width(288.dp).height(320.dp).background(colors.surface).testTag("card")) {
                if (showPreview.value) {
                    RemoteDocumentPreview(document = preview)
                } else {
                    RemoteUiPlayer(document, Modifier.fillMaxWidth())
                }
            }
        }
        compose.onNodeWithText(context.getString(R.string.saturday_title)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.saturday_excerpt)).assertIsDisplayed()
        if (illustrated) {
            compose.onNodeWithContentDescription(context.getString(R.string.club_logo)).assertIsDisplayed()
        }
        val playerImage = screenshot("$name-player")
        compose.runOnIdle { showPreview.value = true }
        val previewImage = screenshot("$name-preview")
        val ink = colors.onSurface.toArgb()
        val muted = colors.onSurfaceVariant.toArgb()
        val title = bounds(playerImage, ink)
        val body = inkBounds(playerImage, muted, splitLines = true)
        val previewBody = inkBounds(previewImage, muted, splitLines = true)
        val density = compose.density.density
        assertTrue("Centered title $title", abs(title.centerX() - playerImage.width / 2) < 4 * density)
        assertTrue("Gap $title $body", body.first().top - title.bottom >= 15 * density)
        compareBounds(title, bounds(previewImage, ink))
        assertEquals("Line count", body.size, previewBody.size)
        // At 300 dpi and font scale 0.9 the View player advances 16 sp text farther than
        // BasicText (up to 24 px per line). Allow one em only at the trailing edge.
        val em = with(compose.density) { 16.sp.toPx() }
        body.zip(previewBody).forEach { (line, previewLine) ->
            compareBounds(line, previewLine, rightTolerance = em)
        }
        if (illustrated) {
            val logo = bounds(playerImage, Purple900.toArgb())
            assertTrue("Logo $logo", abs(logo.width() / density - 48) < 2)
            compareBounds(logo, bounds(previewImage, Purple900.toArgb()))
        }
    }

    @Test
    fun narrowRussianCardScalesWithReaderFont() {
        val document = requireNotNull(RemoteDocument.decode(read("card-ru-light")))
        val scale = mutableStateOf(1f)
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale.value)) {
                Box(Modifier.width(248.dp).background(WanderingTableLightColorScheme.surface).testTag("card")) {
                    RemoteUiPlayer(document, Modifier.fillMaxWidth())
                }
            }
        }
        val normal = screenshot("narrow")
        compose.runOnIdle { scale.value = 1.5f }
        val enlarged = screenshot("narrow-large")
        val colors = WanderingTableLightColorScheme
        for (color in listOf(colors.onSurface, colors.onSurfaceVariant)) {
            val before = bounds(normal, color.toArgb())
            val after = bounds(enlarged, color.toArgb())
            assertTrue("Font scale $before -> $after", after.height() > before.height())
            assertTrue("Clipped $after", after.bottom < enlarged.height)
        }
    }

    @Test
    fun rejectsTruncatedAndFutureDocuments() {
        val bytes = read("card-en-light")
        assertNull(RemoteDocument.decode(bytes.copyOf(40)))
        assertNull(RemoteDocument.decode(bytes.copyOf().apply { this[4] = 2 }))
    }

    private fun read(name: String) = app.assets.open("$name.rc").use { it.readBytes() }

    private fun screenshot(name: String): Bitmap {
        val bitmap = compose.onNodeWithTag("card").captureToImage().asAndroidBitmap()
        File(app.cacheDir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return bitmap
    }

    private fun bounds(bitmap: Bitmap, color: Int): Rect = inkBounds(bitmap, color).single()

    private fun inkBounds(bitmap: Bitmap, color: Int, splitLines: Boolean = false): List<Rect> {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        val blocks = mutableListOf<Rect>()
        val gap = 2 * compose.density.density
        for (index in pixels.indices) {
            if (pixels[index] != color) continue
            val x = index % bitmap.width
            val y = index / bitmap.width
            if (blocks.isEmpty() || (splitLines && y - blocks.last().bottom >= gap)) {
                blocks.add(Rect())
            }
            blocks.last().union(x, y, x + 1, y + 1)
        }
        assertTrue("Missing color ${color.toUInt().toString(16)}", blocks.isNotEmpty())
        return blocks
    }

    private fun compareBounds(player: Rect, preview: Rect, rightTolerance: Float = 4 * compose.density.density) {
        Log.i("Saturday", "Player $player Preview $preview")
        val tolerance = 4 * compose.density.density
        assertTrue(
            "Player $player Preview $preview",
            abs(player.left - preview.left) <= tolerance && abs(player.right - preview.right) <= rightTolerance &&
                abs(player.top - preview.top) <= tolerance && abs(player.bottom - preview.bottom) <= tolerance,
        )
    }
}
