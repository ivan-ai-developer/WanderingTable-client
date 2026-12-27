package ru.gohasoft.wanderingtable.remoteui.prototype

import android.content.res.Configuration
import java.io.File
import java.util.Locale
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteDocument
import ru.gohasoft.wanderingtable.remoteui.authoring.captureNews
import ru.gohasoft.wanderingtable.remoteui.content.illustratedSaturday
import ru.gohasoft.wanderingtable.remoteui.content.saturdayCard

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SaturdayExportTest {
    @Test
    fun exportAndDecode() = runBlocking {
        val app = RuntimeEnvironment.getApplication()
        val output = File(requireNotNull(System.getProperty("saturday.output")))
        output.mkdirs()
        val seen = mutableListOf<ByteArray>()
        for (language in listOf("en", "ru")) {
            for (dark in listOf(false, true)) {
                val config = Configuration(app.resources.configuration).apply {
                    setLocale(Locale.forLanguageTag(language))
                    uiMode = if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
                }
                val context = app.createConfigurationContext(config)
                val theme = if (dark) "dark" else "light"
                val name = "card-$language-$theme.rc"
                val bytes = captureNews(context, saturdayCard, dark)
                assertNotNull(name, RemoteDocument.decode(bytes))
                assertArrayEquals(name, bytes, captureNews(context, saturdayCard, dark))
                assertTrue(name, seen.none { it.contentEquals(bytes) })
                seen.add(bytes)
                output.resolve(name).writeBytes(bytes)
                if (language == "ru" && !dark) {
                    val illustrated = captureNews(context, illustratedSaturday, dark)
                    assertNotNull(RemoteDocument.decode(illustrated))
                    assertArrayEquals(illustrated, captureNews(context, illustratedSaturday, dark))
                    output.resolve("illustrated.rc").writeBytes(illustrated)
                }
            }
        }
        val document = seen.first()
        assertNull(RemoteDocument.decode(document.copyOf(40)))
        // In the alpha26 header the low 16 bits of the first word encode the major version.
        assertNull(RemoteDocument.decode(document.copyOf().apply { this[4] = 2 }))
    }
}
