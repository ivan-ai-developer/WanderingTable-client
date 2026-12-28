package ru.gohasoft.wanderingtable.remoteui.publisher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.core.graphics.drawable.toBitmap
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import org.json.JSONObject
import ru.gohasoft.wanderingtable.remoteui.authoring.captureNews
import ru.gohasoft.wanderingtable.remoteui.authoring.captureNewsDetail

/** Shared by export and publish. The latter never reads the last export from disk. */
internal suspend fun prepareNews(
    context: Context,
    selected: SelectedNews,
    translations: Translations = translations(),
): PreparedVariants {
    val (path, id, news) = selected
    val documents = captureVariants(context, path, translations) { local, dark, checkString ->
        checkString(news.title)
        checkString(news.content)
        captureNews(local, news, dark, checkString)
    }
    val detail = selected.detailId?.let { detailId ->
        val variants = captureVariants(context, path, translations) { local, dark, checkString ->
            captureNewsDetail(local, news, dark, checkString)
        }
        RemoteVariants(path, detailId, "COMPONENT", variants)
    }
    val local = context.forNews(news.nativeLanguage, dark = false)
    val cover = news.cover?.let { resource ->
        val image = requireNotNull(local.getDrawable(resource)).toBitmap()
        // The notes API accepts JPEG. Composite transparent vector backgrounds onto white.
        val opaque = Bitmap.createBitmap(image.width, image.height, Bitmap.Config.ARGB_8888)
        Canvas(opaque).apply {
            drawColor(Color.WHITE)
            drawBitmap(image, 0f, 0f, null)
        }
        ByteArrayOutputStream().use {
            check(opaque.compress(Bitmap.CompressFormat.JPEG, 92, it)) { "$path — не удалось подготовить обложку" }
            it.toByteArray()
        }
    }
    val native = NativeNews(local.getString(news.title), local.getString(news.content), cover)
    return PreparedVariants(path, id, documents, native, detail)
}

/** Local files only. The native note uses one locale, independently of the card variants. */
internal suspend fun exportNews(
    context: Context,
    selected: SelectedNews,
    output: File,
    translations: Translations = translations(),
): PreparedVariants {
    val variants = prepareNews(context, selected, translations)
    val (path, id, news) = selected
    val native = context.forNews(news.nativeLanguage, dark = false)
    val metadata = JSONObject()
        .put("source", path)
        .put("cardDocumentId", id)
        .put("formatVersion", RemoteVariants.FORMAT)
        .put("variants", JSONObject(variants.hashes))
        .put("nativeLanguage", news.nativeLanguage.tag)
        .put("title", variants.native.title)
        .put("content", variants.native.content)

    output.mkdirs()
    val cover = output.resolve("cover.png")
    val coverId = news.cover
    if (coverId != null) {
        val bitmap = requireNotNull(native.getDrawable(coverId)).toBitmap()
        cover.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        metadata.put("cover", cover.name)
    } else {
        // The last export may have been an illustrated note.
        Files.deleteIfExists(cover.toPath())
    }
    val detail = variants.detail
    if (detail != null) {
        metadata.put("detailDocumentId", detail.id).put("detailVariants", JSONObject(detail.hashes))
        detail.writeTo(output, "detail")
    } else {
        variants.hashes.keys.forEach { Files.deleteIfExists(output.resolve("detail-$it.rc").toPath()) }
    }
    variants.writeTo(output)
    output.resolve("news.json").writeText(metadata.toString(2) + "\n")
    return variants
}
