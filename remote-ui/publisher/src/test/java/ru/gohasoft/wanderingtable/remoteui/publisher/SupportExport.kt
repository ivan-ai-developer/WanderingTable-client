package ru.gohasoft.wanderingtable.remoteui.publisher

import android.content.Context
import java.io.File
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ru.gohasoft.wanderingtable.core.remotecompose.isRemoteDialNumber
import ru.gohasoft.wanderingtable.remoteui.content.SUPPORT_PREVIEW_PHONE
import ru.gohasoft.wanderingtable.remoteui.content.captureSupport
import ru.gohasoft.wanderingtable.remoteui.desktop.DialogProcess
import ru.gohasoft.wanderingtable.remoteui.desktop.NewsPublication
import ru.gohasoft.wanderingtable.remoteui.desktop.PublicationFailure
import ru.gohasoft.wanderingtable.remoteui.desktop.checkStatus

internal class SupportVariants(documents: Map<String, ByteArray>) :
    RemoteVariants("Support.kt", "support", "SCREEN", documents) {

    data class Result(val revision: String, val changed: Boolean)

    fun publish(client: OkHttpClient, base: HttpUrl, draft: RemoteDraft): Result {
        if (draft.info.hashes("active") == hashes) return Result(draft.info.revision(), false)
        val tag = stage(client, base, draft)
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
    })
}

internal fun publishSupport(context: Context, client: OkHttpClient, server: HttpUrl): SupportVariants.Result {
    val base = server.newBuilder().addPathSegment("remote-ui").addPathSegment("support").build()
    val draft = loadDraft(client, base, "SCREEN")
    val phone = draft.info.optString("supportPhone").takeIf { it.isNotBlank() && it != "null" }
        ?: throw PublicationFailure("Сервер не предоставил номер клуба. Проверьте поддержку API 5.7")
    val prepared = runBlocking { prepareSupport(context, phone) }
    return prepared.publish(client, base, draft)
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExportSupport {
    @Test fun export() = runBlocking {
        val phone = System.getProperty("support.phone").orEmpty().ifBlank { SUPPORT_PREVIEW_PHONE }
        val prepared = prepareSupport(RuntimeEnvironment.getApplication(), phone)
        val output = File(requireNotNull(System.getProperty("support.output"))).apply { mkdirs() }
        prepared.writeTo(output, "support")
        println("Support.kt → $output")
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PublishSupport {
    @Test fun publish() {
        val publication = NewsPublication(requireNotNull(System.getProperty("news.server")))
        val credentials = DialogProcess.login(publication.server.toString(), "support")
            ?: return println("Публикация отменена до входа")
        val result = publication.withSession(credentials) { client, server ->
            publishSupport(RuntimeEnvironment.getApplication(), client, server)
        }
        val status = if (result.changed) "Экран поддержки опубликован" else "Изменений нет"
        println("$status. ${publication.server}  id=support  revision=${result.revision}")
    }
}
