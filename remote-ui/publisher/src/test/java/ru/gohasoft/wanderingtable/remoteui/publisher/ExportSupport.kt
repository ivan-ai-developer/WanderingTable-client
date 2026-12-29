package ru.gohasoft.wanderingtable.remoteui.publisher

import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ru.gohasoft.wanderingtable.remoteui.content.SUPPORT_PHONE

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExportSupport {
    @Test fun export() = runBlocking {
        val phone = System.getProperty("support.phone").orEmpty().ifBlank { SUPPORT_PHONE }
        val prepared = prepareSupport(RuntimeEnvironment.getApplication(), phone)
        val output = File(requireNotNull(System.getProperty("support.output"))).apply { mkdirs() }
        prepared.writeTo(output, "support")
        println("Support.kt → $output")
    }
}
