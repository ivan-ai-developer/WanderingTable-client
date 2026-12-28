package ru.gohasoft.wanderingtable.remoteui.publisher

import java.io.File
import ru.gohasoft.wanderingtable.remoteui.authoring.News

internal data class SelectedNews(val path: String, val id: String, val news: News) {
    val detailId: String? = news.detail?.let { "$id-detail" }
}

internal class NewsCatalog(private val sources: Map<String, News>) {
    fun select(file: String, root: File): SelectedNews {
        require(file.isNotBlank()) { "Укажите файл новости, например -Pfile=SummerTournament.kt" }
        val input = File(file.replace('\\', '/')).normalize()
        val path = if (input.isAbsolute) input.relativeTo(root).invariantSeparatorsPath else input.invariantSeparatorsPath
        val matches = sources.keys.filter {
            it == path || (!input.isAbsolute && it.endsWith("/$path"))
        }
        require(matches.isNotEmpty()) {
            "Новость «$file» не найдена. Проверьте путь и @NewsSource. Доступны: ${sources.keys.joinToString()}"
        }
        require(matches.size == 1) {
            "Неоднозначное имя «$file». Укажите путь к одному из файлов: ${matches.joinToString()}"
        }

        val byId = mutableMapOf<String, String>()
        val entries = sources.map { (source, news) ->
            val id = news.cardDocumentId ?: defaultId(source)
            require(id.matches(serverId)) {
                "$source — недопустимый cardDocumentId «$id». Укажите явно ID по шаблону $serverId"
            }
            val other = byId.put(id, source)
            require(other == null) {
                "Одинаковый cardDocumentId «$id» у $other и $source. Задайте разные ID явно"
            }
            SelectedNews(source, id, news).also { selected ->
                selected.detailId?.let { detailId ->
                    require(detailId.matches(serverId) && byId.put(detailId, source) == null) {
                        "$source — недопустимый или занятый detailDocumentId «$detailId»"
                    }
                }
            }
        }
        return entries.single { it.path == matches.single() }
    }

    private fun defaultId(path: String): String = path.substringAfterLast('/').removeSuffix(".kt")
        .replace(Regex("([A-Z]+)([A-Z][a-z])"), "$1-$2")
        .replace(Regex("([a-z0-9])([A-Z])"), "$1-$2")
        .replace('_', '-')
        .lowercase()

    private companion object {
        val serverId = Regex("[a-z][a-z0-9-]{0,63}")
    }
}
