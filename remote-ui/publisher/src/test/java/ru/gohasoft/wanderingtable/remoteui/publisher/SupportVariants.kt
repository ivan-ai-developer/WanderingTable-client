package ru.gohasoft.wanderingtable.remoteui.publisher

import android.content.Context
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import ru.gohasoft.wanderingtable.domain.remoteui.model.isRemoteDialNumber
import ru.gohasoft.wanderingtable.remoteui.content.SUPPORT_PHONE
import ru.gohasoft.wanderingtable.remoteui.content.captureSupport
import ru.gohasoft.wanderingtable.remoteui.desktop.checkStatus

internal class SupportVariants(documents: Map<String, ByteArray>, private val phone: String) :
    RemoteVariants("Support.kt", "support", "SCREEN", documents) {

    data class Result(val revision: String, val changed: Boolean)

    fun publish(client: OkHttpClient, base: HttpUrl, draft: RemoteDraft): Result {
        if (draft.info.hashes("active") == hashes) return Result(draft.info.revision(), false)
        val tag = stage(client, base, draft, supportPhone = phone)
        val request = Request.Builder().url(base.newBuilder().addPathSegment("publish").build())
            .header("If-Match", tag).post(ByteArray(0).toRequestBody()).build()
        return client.newCall(request).execute().use { response ->
            response.checkStatus("POST publish")
            val result = parseMetadata(JSONObject(response.body.string()))
            check(result.hashes("active") == hashes)
            Result(result.revision(), true)
        }
    }
}

internal suspend fun prepareSupport(context: Context, phone: String): SupportVariants {
    require(phone.length <= 32 && isRemoteDialNumber(phone.replace(" ", ""))) {
        "Support.kt — ожидается международный номер клуба, допустимы пробелы"
    }
    return SupportVariants(captureVariants(context, "Support.kt", translations()) { local, dark, check ->
        captureSupport(local, dark, phone, check)
    }, phone)
}

internal fun publishSupport(context: Context, client: OkHttpClient, server: HttpUrl): SupportVariants.Result {
    val base = server.newBuilder().addPathSegment("remote-ui").addPathSegment("support").build()
    val prepared = runBlocking { prepareSupport(context, SUPPORT_PHONE) }
    val draft = loadDraft(client, base, "SCREEN")
    return prepared.publish(client, base, draft)
}
