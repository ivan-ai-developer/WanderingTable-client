package ru.gohasoft.wanderingtable.remoteui.publisher

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ru.gohasoft.wanderingtable.remoteui.content.SUPPORT_PHONE
import ru.gohasoft.wanderingtable.remoteui.desktop.DialogProcess
import ru.gohasoft.wanderingtable.remoteui.desktop.NewsPublication

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PublishSupport {
    @Test fun publish() {
        val publication = NewsPublication(requireNotNull(System.getProperty("news.server")))
        val credentials = DialogProcess.login(publication.server.toString(), "support")
            ?: return println("Публикация отменена до входа")
        val result = publication.withSession(credentials) { client, server ->
            publishSupport(RuntimeEnvironment.getApplication(), client, server)
        }
        val status = if (result.changed) "Экран поддержки опубликован" else "Изменений нет"
        println("$status. ${publication.server}  id=support  phone=$SUPPORT_PHONE  revision=${result.revision}")
    }
}
