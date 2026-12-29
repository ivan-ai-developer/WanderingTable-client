package ru.gohasoft.wanderingtable.remoteui.publisher

import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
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
