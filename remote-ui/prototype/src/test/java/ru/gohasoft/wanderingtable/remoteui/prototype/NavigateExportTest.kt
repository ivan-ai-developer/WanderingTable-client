package ru.gohasoft.wanderingtable.remoteui.prototype

import androidx.compose.remote.creation.compose.layout.RemoteColumn
import androidx.compose.remote.creation.compose.layout.RemoteText
import androidx.compose.remote.creation.compose.modifier.RemoteModifier
import androidx.compose.remote.creation.compose.modifier.clickable
import androidx.compose.remote.creation.compose.state.rs
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ru.gohasoft.wanderingtable.core.deeplink.DeepLink
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteDocument
import ru.gohasoft.wanderingtable.remoteui.authoring.captureScreen
import ru.gohasoft.wanderingtable.remoteui.authoring.navigate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NavigateExportTest {
    @Test
    fun exportInternalDestinations() = runBlocking {
        val bytes = captureScreen(RuntimeEnvironment.getApplication(), dark = false) {
            RemoteColumn {
                RemoteText(text = "News".rs, modifier = RemoteModifier.clickable(navigate(DeepLink.News("n1"))))
                RemoteText(text = "Event".rs, modifier = RemoteModifier.clickable(navigate(DeepLink.Event("e2"))))
            }
        }
        assertNotNull(RemoteDocument.decode(bytes))
        val wire = bytes.toString(Charsets.ISO_8859_1)
        assertTrue("wanderingtable://news/n1" in wire)
        assertTrue("wanderingtable://events/e2" in wire)
        val output = File(requireNotNull(System.getProperty("saturday.output")))
        output.mkdirs()
        output.resolve("navigate.rc").writeBytes(bytes)
    }
}
