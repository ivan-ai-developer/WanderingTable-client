package ru.gohasoft.wanderingtable.remoteui.publisher

import java.io.File
import java.security.MessageDigest
import java.util.Base64
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import ru.gohasoft.wanderingtable.core.domain.model.remoteui.RemoteUiVariant
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteDocument
import ru.gohasoft.wanderingtable.remoteui.desktop.PublicationFailure
import ru.gohasoft.wanderingtable.remoteui.desktop.checkStatus
import ru.gohasoft.wanderingtable.remoteui.desktop.draftTag

internal data class RemoteDraft(val tag: String, val info: JSONObject)

internal fun loadDraft(client: OkHttpClient, base: HttpUrl, kind: String): RemoteDraft {
    fun read(response: okhttp3.Response): RemoteDraft {
        val info = JSONObject(response.body.string())
        check(info.getString("id") == base.pathSegments.last() && info.getString("kind") == kind)
        return RemoteDraft(response.draftTag(), info)
    }

    val request = Request.Builder().url(base.newBuilder().addPathSegment("draft").build()).build()
    client.newCall(request).execute().use { response ->
        if (response.code != 404) {
            response.checkStatus("GET draft")
            return read(response)
        }
    }
    val create = Request.Builder().url(base.newBuilder().addQueryParameter("kind", kind).build())
        .post(ByteArray(0).toRequestBody()).build()
    return client.newCall(create).execute().use { response ->
        response.checkStatus("POST create")
        read(response)
    }
}

/** One checked in-memory snapshot. Network code never collects a mixture of files from disk. */
internal open class RemoteVariants(
    protected val source: String,
    val id: String,
    private val kind: String,
    documents: Map<String, ByteArray>,
) {
    private val bytes = documents.mapValues { it.value.copyOf() }
    val hashes: Map<String, String>

    init {
        val expected = setOf("en-light", "en-dark", "ru-light", "ru-dark")
        require(bytes.keys == expected) { "$source — отсутствуют ${expected - bytes.keys}, лишние ${bytes.keys - expected}" }
        hashes = bytes.mapValues { (key, document) ->
            require(document.size in 1..RemoteUiVariant.MAX_BYTES) { "$source ($key) — размер вне диапазона 1..1 МиБ" }
            require(RemoteDocument.decode(document) != null) { "$source ($key) — плеер отклонил документ" }
            MessageDigest.getInstance("SHA-256").digest(document).joinToString("") { "%02x".format(it) }
        }
    }

    fun writeTo(directory: File, prefix: String = "card") {
        bytes.forEach { (key, data) -> directory.resolve("$prefix-$key.rc").writeBytes(data) }
    }

    protected fun JSONObject.revision(): String = optString("activeRevision").also {
        check(it.matches(Regex("[a-zA-Z0-9-]{1,64}")) && it != "null") { "$source — нет ревизии" }
    }

    protected fun JSONObject.hashes(field: String): Map<String, String>? {
        val index = optJSONObject(field)?.optJSONObject("binary") ?: return null
        if (index.optString("formatVersion") != FORMAT) return null
        val values = index.optJSONObject("variants") ?: return null
        return hashes.keys.associateWith { values.optString(it) }
    }

    protected fun parseMetadata(info: JSONObject): JSONObject {
        require(info.optString("id") == id && info.optString("kind") == kind) { "$source — неверный документ" }
        return info
    }

    /** Never re-read a new version on a conflict. An unfinished draft can be resumed only if it matches. */
    internal fun stage(
        client: OkHttpClient,
        base: HttpUrl,
        current: RemoteDraft = loadDraft(client, base, kind),
        supportPhone: String? = null,
    ): String {
        val (etag, info) = current
        val previous = info.hashes("active")
        val changed = hashes.keys.filter { hashes.getValue(it) != previous?.get(it) }
        if (changed.isEmpty() || info.hashes("draft") == hashes) return etag

        val active = info.optJSONObject("active")
        val draft = info.getJSONObject("draft")
        val clean = if (active == null) etag == "\"draft-1\"" else sameMetadata(active, draft)
        if (!clean) throw PublicationFailure("$source — на сервере есть другие неопубликованные изменения. Черновик сохранён")

        val variants = JSONObject()
        hashes.forEach { (key, hash) ->
            val part = JSONObject().put("sha256", hash)
            if (key in changed) part.put("data", Base64.getEncoder().encodeToString(bytes.getValue(key)))
            variants.put(key, part)
        }
        val json = JSONObject().put("id", id).put("kind", kind)
            .put("formatVersion", FORMAT).put("variants", variants)
        supportPhone?.let { json.put("supportPhone", it) }
        val upload = Request.Builder().url(base.newBuilder().addPathSegment("variants").build())
            .header("If-Match", etag)
            .put(json.toString().toRequestBody("application/json".toMediaType()))
            .build()
        return client.newCall(upload).execute().use { response ->
            response.checkStatus("PUT variants")
            check(parseMetadata(JSONObject(response.body.string())).hashes("draft") == hashes) {
                "$source — сервер не подтвердил загруженный набор"
            }
            response.draftTag()
        }
    }

    // JSON object order is immaterial, including v1 dictionary and resource maps.
    private fun sameMetadata(a: JSONObject, b: JSONObject): Boolean {
        if (a.length() != b.length()) return false
        return a.keys().asSequence().all { key ->
            if (!b.has(key)) return@all false
            val left = a.get(key)
            val right = b.get(key)
            if (left is JSONObject && right is JSONObject) sameMetadata(left, right) else left == right
        }
    }

    companion object {
        const val FORMAT = "1.1.0"
    }
}
