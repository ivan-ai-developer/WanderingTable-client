package ru.gohasoft.wanderingtable.remoteui.publisher

import android.content.Context
import android.util.TypedValue
import android.util.Xml
import java.io.File
import org.xmlpull.v1.XmlPullParser
import ru.gohasoft.wanderingtable.remoteui.authoring.NewsLanguage

/** AAPT already validates resource references. Track presence before Android silently falls back. */
internal class Translations(private val res: File) {
    private val byLanguage = mutableMapOf<NewsLanguage, Set<String>>()

    fun requireString(context: Context, language: NewsLanguage, resource: Int) {
        val names = byLanguage.getOrPut(language) { declaredNames(language) }
        val value = TypedValue()
        var id = resource
        val visited = mutableSetOf<Int>()
        while (visited.add(id)) {
            val name = context.resources.getResourceEntryName(id)
            require(name in names) { "Нет перевода @string/$name (${language.tag})" }
            context.resources.getValue(id, value, false)
            if (value.type != TypedValue.TYPE_REFERENCE) break
            id = value.data
        }
        require(context.getString(resource).isNotBlank()) { "Пустой перевод @string/${context.resources.getResourceEntryName(resource)}" }
    }

    private fun declaredNames(language: NewsLanguage): Set<String> = buildSet {
        val directory = res.resolve(if (language == NewsLanguage.EN) "values" else "values-${language.tag}")
        for (file in directory.listFiles().orEmpty().filter { it.extension == "xml" }) {
            file.inputStream().use { stream ->
                val xml = Xml.newPullParser()
                xml.setInput(stream, "UTF-8")
                while (xml.next() != XmlPullParser.END_DOCUMENT) {
                    if (xml.eventType != XmlPullParser.START_TAG || xml.depth != 2) continue
                    if (xml.name == "string" || (xml.name == "item" && xml.getAttributeValue(null, "type") == "string")) {
                        xml.getAttributeValue(null, "name")?.let { add(it) }
                    }
                }
            }
        }
    }
}
