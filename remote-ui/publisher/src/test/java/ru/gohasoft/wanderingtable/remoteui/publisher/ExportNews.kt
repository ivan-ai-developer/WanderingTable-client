package ru.gohasoft.wanderingtable.remoteui.publisher

import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ru.gohasoft.wanderingtable.remoteui.content.newsRegistry

/** Entry point of the exportNews Gradle task. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExportNews {
    @Test
    fun export() = runBlocking {
        val root = File(requireNotNull(System.getProperty("news.root")))
        val selected = NewsCatalog(newsRegistry).select(requireNotNull(System.getProperty("news.file")), root)
        val output = File(requireNotNull(System.getProperty("news.output")))
        exportNews(RuntimeEnvironment.getApplication(), selected, output)
        println("${selected.path} -> ${selected.id} -> $output")
    }
}
