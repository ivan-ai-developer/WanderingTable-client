package ru.gohasoft.wanderingtable.remoteui.publisher

import android.content.res.Configuration
import android.graphics.BitmapFactory
import java.io.File
import java.util.Base64
import java.util.Locale
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteDocument
import ru.gohasoft.wanderingtable.remoteui.content.newsRegistry

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ru-night-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NewsExportTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun missingTranslationIsReportedEvenWhenAndroidCanResolveTheFallback() = runBlocking {
        val source = NewsCatalog(newsRegistry).select("SummerTournament.kt", File(".").absoluteFile)
        val original = File(requireNotNull(System.getProperty("news.res")))
        val saved = folder.newFile("news.json").apply { writeText("unchanged") }
        for ((language, key) in listOf("ru" to "summer_caption", "en" to "summer_title")) {
            val res = folder.newFolder(language)
            for (dir in listOf("values", "values-ru")) {
                val target = res.resolve(dir).apply { mkdirs() }
                for (file in original.resolve(dir).listFiles().orEmpty().filter { it.extension == "xml" }) {
                    val xml = file.readText()
                    val omit = dir == if (language == "en") "values" else "values-ru"
                    target.resolve(file.name).writeText(if (omit) xml.replace(key, "missing") else xml)
                }
            }
            val failure = runCatching {
                exportNews(RuntimeEnvironment.getApplication(), source, folder.root, Translations(res))
            }.exceptionOrNull()
            val message = failure?.message.orEmpty()
            for (part in listOf("SummerTournament.kt", "$language-light", key)) {
                assertTrue(message, part in message)
            }
            assertEquals("unchanged", saved.readText())
        }
    }

    @Test
    fun preparationRejectsIncompleteOversizeAndUnreadableVariants() {
        val all = listOf("ru-dark", "en-dark", "en-light", "ru-light").associateWith { byteArrayOf(1) }
        for (invalid in listOf(all - "ru-dark", all + ("ru-dark" to ByteArray(1048577)), all)) {
            val failure = runCatching { PreparedVariants("Example.kt", "example", invalid, NativeNews("Title", "Text", null)) }.exceptionOrNull()
            val message = failure?.message.orEmpty()
            assertTrue(message, "Example.kt" in message && "ru-dark" in message)
        }
    }

    @Test
    fun uploadUsesActiveHashesAndDraftPreconditionWithoutRetryingConflicts() = runBlocking {
        val source = NewsCatalog(newsRegistry).select("SummerTournament.kt", File(".").absoluteFile)
        val prepared = exportNews(RuntimeEnvironment.getApplication(), source, folder.root)
        val client = OkHttpClient()
        val server = MockWebServer()
        val url = server.url("/api/remote-ui/${source.id}")
        fun info(hashes: Map<String, String>?) = JSONObject().put("id", source.id).put("kind", "COMPONENT")
            .put("draft", if (hashes == null) JSONObject() else JSONObject().put("binary", JSONObject()
                .put("formatVersion", "1.1.0").put("variants", JSONObject(hashes))))
        fun draft(hashes: Map<String, String>?) {
            val info = info(hashes)
            if (hashes != null) info.put("active", info.get("draft")).put("activeRevision", "previous")
            server.enqueue(MockResponse().setHeader("ETag", "\"draft-1\"").setBody(info.toString()))
        }
        try {
            for (changed in listOf(prepared.hashes.keys, setOf("ru-dark", "ru-light"), emptySet())) {
                draft(if (changed.size == 4) null else prepared.hashes.mapValues { (key, hash) ->
                    if (key in changed) "0".repeat(64) else hash
                })
                if (changed.isNotEmpty()) server.enqueue(MockResponse().setHeader("ETag", "\"draft-2\"")
                    .setBody(info(prepared.hashes).toString()))
                assertEquals(if (changed.isEmpty()) "\"draft-1\"" else "\"draft-2\"", prepared.stage(client, url))
                assertEquals("/api/remote-ui/${source.id}/draft", server.takeRequest().path)
                if (changed.isEmpty()) continue
                val request = server.takeRequest()
                assertEquals("PUT", request.method)
                assertEquals("/api/remote-ui/${source.id}/variants", request.path)
                assertEquals("\"draft-1\"", request.getHeader("If-Match"))
                val body = JSONObject(request.body.readUtf8())
                assertEquals("COMPONENT", body.getString("kind"))
                assertEquals("1.1.0", body.getString("formatVersion"))
                assertEquals(source.id, body.getString("id"))
                for ((key, hash) in prepared.hashes) {
                    val part = body.getJSONObject("variants").getJSONObject(key)
                    assertEquals(hash, part.getString("sha256"))
                    assertEquals(key in changed, part.has("data"))
                    if (key in changed) assertArrayEquals(
                        folder.root.resolve("card-$key.rc").readBytes(),
                        Base64.getDecoder().decode(part.getString("data")),
                    )
                }
            }
            draft(null)
            server.enqueue(MockResponse().setResponseCode(412))
            val failure = runCatching { prepared.stage(client, url) }.exceptionOrNull()
            assertTrue(failure?.message.orEmpty().contains("412"))
            assertEquals(7, server.requestCount)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun exportResolvesNativeLocaleCoverAndEveryCardFromOneSource() = runBlocking {
        val app = RuntimeEnvironment.getApplication()
        val catalog = NewsCatalog(newsRegistry)
        val output = folder.root
        for ((file, language) in listOf("SummerTournament.kt" to "ru", "SaturdayCard.kt" to "en")) {
            val selected = catalog.select(file, File(".").absoluteFile)
            val resources = app.createConfigurationContext(Configuration(app.resources.configuration).apply {
                setLocale(Locale.forLanguageTag(language))
                uiMode = Configuration.UI_MODE_NIGHT_NO
            })
            val native = exportNews(app, selected, output).native
            val metadata = JSONObject(output.resolve("news.json").readText())
            assertEquals(selected.id, metadata.getString("cardDocumentId"))
            assertEquals(language, metadata.getString("nativeLanguage"))
            assertEquals(resources.getString(selected.news.title), metadata.getString("title"))
            assertEquals(resources.getString(selected.news.content), metadata.getString("content"))
            assertEquals(metadata.getString("title"), native.title)
            assertEquals(metadata.getString("content"), native.content)
            if (selected.news.cover != null) {
                val jpeg = requireNotNull(native.jpeg)
                assertArrayEquals(byteArrayOf(-1, -40), jpeg.copyOf(2))
                assertNotNull(BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size))
                val png = output.resolve(metadata.getString("cover")).readBytes()
                assertNotNull(BitmapFactory.decodeByteArray(png, 0, png.size))
            } else {
                assertTrue(native.jpeg == null)
                assertFalse(metadata.has("cover"))
                assertFalse(output.resolve("cover.png").exists())
            }

            val variants = listOf("ru-light", "ru-dark", "en-light", "en-dark").associateWith { variant ->
                val detail = output.resolve("detail-$variant.rc")
                if (file == "SummerTournament.kt") {
                    assertEquals("${selected.id}-detail", metadata.getString("detailDocumentId"))
                    assertTrue(metadata.getJSONObject("detailVariants").has(variant))
                    assertNotNull(variant, RemoteDocument.decode(detail.readBytes()))
                } else {
                    assertFalse(detail.exists())
                    assertFalse(metadata.has("detailDocumentId"))
                }
                val bytes = output.resolve("card-$variant.rc").readBytes()
                assertNotNull(variant, RemoteDocument.decode(bytes))
                bytes
            }
            assertEquals(4, variants.values.map { it.toList() }.distinct().size)
            val second = folder.newFolder(file)
            exportNews(app, selected, second)
            for ((variant, bytes) in variants) {
                assertArrayEquals(variant, bytes, second.resolve("card-$variant.rc").readBytes())
            }
            assertTrue(metadata.getString("source").endsWith("/$file"))
        }
    }
}
