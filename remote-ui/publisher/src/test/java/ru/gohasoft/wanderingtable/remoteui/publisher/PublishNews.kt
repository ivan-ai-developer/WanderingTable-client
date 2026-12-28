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
import ru.gohasoft.wanderingtable.remoteui.desktop.DialogProcess
import ru.gohasoft.wanderingtable.remoteui.desktop.NewsPublication

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PublishNews {
    @Test
    fun publish() = runBlocking {
        val root = File(requireNotNull(System.getProperty("news.root")))
        val file = requireNotNull(System.getProperty("news.file"))
        val path = if (file == "@choose") {
            DialogProcess.choose(newsRegistry.keys.sorted()) ?: return@runBlocking println("Выбор новости отменён")
        } else file
        val selected = NewsCatalog(newsRegistry).select(path, root)
        val publication = NewsPublication(requireNotNull(System.getProperty("news.server")))
        val variants = prepareNews(RuntimeEnvironment.getApplication(), selected)
        val target = "${publication.server}  cardDocumentId=${selected.id}" +
            selected.detailId?.let { "  detailDocumentId=$it" }.orEmpty()
        println("${selected.path} → $target")
        val count = variants.hashes.size + (variants.detail?.hashes?.size ?: 0)
        println("Проверено вариантов: $count. Введите почту и пароль в окне «Публикация Remote UI».")
        val credentials = DialogProcess.login(publication.server.toString(), selected.id)
            ?: return@runBlocking println("Публикация отменена до входа")
        val result = publication.withSession(credentials, variants::publish)
        val status = if (result.changed) "Новость опубликована" else "Изменений нет"
        println("$status. $target  newsId=${result.newsId}  revision=${result.revision}")
    }
}
