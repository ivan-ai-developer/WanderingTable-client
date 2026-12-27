package ru.gohasoft.wanderingtable.remoteui.publisher

import android.content.Context
import android.content.res.Configuration
import android.util.DisplayMetrics
import java.io.File
import java.util.Locale
import ru.gohasoft.wanderingtable.remoteui.authoring.NewsLanguage

internal fun translations() = Translations(File(requireNotNull(System.getProperty("news.res"))))

internal suspend fun captureVariants(
    context: Context,
    path: String,
    translations: Translations,
    capture: suspend (Context, Boolean, (Int) -> Unit) -> ByteArray,
): Map<String, ByteArray> = buildMap {
    for (language in NewsLanguage.entries) {
        for (dark in listOf(false, true)) {
            val theme = if (dark) "dark" else "light"
            val variant = "${language.tag}-$theme"
            val local = context.forNews(language, dark)
            try {
                put(variant, capture(local, dark) { translations.requireString(local, language, it) })
            } catch (error: Exception) {
                throw IllegalStateException("$path ($variant) — ${error.message}", error)
            }
        }
    }
}

internal fun Context.forNews(language: NewsLanguage, dark: Boolean): Context =
    createConfigurationContext(Configuration(resources.configuration).apply {
        setLocale(Locale.forLanguageTag(language.tag))
        densityDpi = DisplayMetrics.DENSITY_DEFAULT
        uiMode = if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
    })
