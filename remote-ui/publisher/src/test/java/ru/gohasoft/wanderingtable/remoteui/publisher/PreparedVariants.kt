package ru.gohasoft.wanderingtable.remoteui.publisher

import java.util.Base64
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import ru.gohasoft.wanderingtable.remoteui.desktop.checkStatus

internal class NativeNews(val title: String, val content: String, val jpeg: ByteArray?)

internal class PreparedVariants(
    source: String,
    id: String,
    documents: Map<String, ByteArray>,
    val native: NativeNews,
    val detail: RemoteVariants? = null,
) : RemoteVariants(source, id, "COMPONENT", documents) {
    data class Publication(val newsId: String, val revision: String, val changed: Boolean)

    fun publish(client: OkHttpClient, server: HttpUrl): Publication {
        val base = server.newBuilder().addPathSegment("remote-ui").addPathSegment(id).build()
        val tag = stage(client, base)
        // The native note can change even when all four card hashes match the active revision.
        val payload = JSONObject()
            .put("binary", JSONObject().put("formatVersion", FORMAT).put("variants", JSONObject(hashes)))
            .put("title", native.title).put("content", native.content)
        if (detail != null) {
            val url = server.newBuilder().addPathSegment("remote-ui").addPathSegment(detail.id).build()
            val detailTag = detail.stage(client, url)
            payload.put("detail", JSONObject()
                .put("id", detail.id).put("tag", detailTag)
                .put("binary", JSONObject().put("formatVersion", FORMAT).put("variants", JSONObject(detail.hashes))))
        } else {
            payload.put("removeDetail", true)
        }
        native.jpeg?.let { payload.put("imageBase64", Base64.getEncoder().encodeToString(it)) }
        val request = Request.Builder().url(base.newBuilder().addPathSegment("publish-news").build())
            .header("If-Match", tag)
            .post(payload.toString().toRequestBody("application/json".toMediaType())).build()
        val result = client.newCall(request).execute().use { response ->
            response.checkStatus("POST publish-news")
            JSONObject(response.body.string())
        }
        val document = parseMetadata(result.getJSONObject("document"))
        check(document.hashes("active") == hashes) { "$source — сервер не подтвердил опубликованный набор" }
        val newsId = result.getString("newsId")
        check(newsId.matches(Regex("[a-zA-Z0-9-]{1,64}")) && newsId != "null")
        return Publication(newsId, document.revision(), result.getBoolean("changed"))
    }
}
