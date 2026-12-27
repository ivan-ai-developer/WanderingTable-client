package ru.gohasoft.wanderingtable.remoteui.desktop

import java.io.IOException
import java.net.InetAddress
import java.net.Proxy
import java.util.concurrent.TimeUnit
import okhttp3.Dns
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class Credentials(val email: String, val password: CharArray)

fun publicationServer(value: String): HttpUrl {
    val url = value.toHttpUrlOrNull()
    require(url != null && url.username.isEmpty() && url.password.isEmpty() &&
        url.query == null && url.fragment == null && (url.isHttps || url.host in loopback)
    ) { "Для wt.newsServer укажите HTTPS или HTTP через localhost без учётных данных и параметров" }
    return url
}

private val loopback = setOf("localhost", "127.0.0.1", "::1")
private val json = "application/json; charset=utf-8".toMediaType()

/** One short-lived session in a forked JVM. Never include a response body or transport exception in Gradle reports. */
class NewsPublication(value: String) {
    val server = publicationServer(value)
    private val http = OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .retryOnConnectionFailure(false)
        .callTimeout(60, TimeUnit.SECONDS)
        .apply {
            if (server.host in loopback) {
                proxy(Proxy.NO_PROXY)
                dns(Dns { host ->
                    if (host == "localhost") listOf(InetAddress.getLoopbackAddress()) else Dns.SYSTEM.lookup(host)
                })
            }
        }.build()

    fun <T> withSession(credentials: Credentials, publish: (OkHttpClient, HttpUrl) -> T): T {
        try {
            val tokens = try {
                if (credentials.email.isBlank() || credentials.password.isEmpty()) {
                    throw PublicationFailure("Укажите почту и пароль")
                }
                val login = buildJsonObject {
                    put("email", credentials.email.trim())
                    put("password", credentials.password.concatToString())
                }
                auth("login", login) { body ->
                    val response = Json.parseToJsonElement(body).jsonObject
                    fun token(name: String) = response.getValue(name).jsonPrimitive.let {
                        require(it.isString && it.content.isNotBlank())
                        it.content
                    }
                    token("accessToken") to token("refreshToken")
                }
            } finally {
                credentials.password.fill('\u0000')
            }
            try {
                val client = http.newBuilder().addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("Authorization", "Bearer ${tokens.first}").build()
                    chain.proceed(request)
                }.build()
                return publish(client, server)
            } finally {
                try {
                    auth("logout", buildJsonObject { put("refreshToken", tokens.second) }) { }
                } catch (_: Exception) {
                    println("Сервер не подтвердил завершение сеанса. Локально токены не сохраняются.")
                }
            }
        } catch (failure: PublicationFailure) {
            throw failure
        } catch (_: IOException) {
            throw PublicationFailure("Ошибка соединения с сервером. Проверьте адрес и состояние публикации перед повтором")
        } catch (_: Exception) {
            throw PublicationFailure("Неожиданный ответ сервера. Проверьте версию API Remote UI и состояние черновика")
        } finally {
            http.connectionPool.evictAll()
        }
    }

    private fun <T> auth(action: String, data: JsonElement, result: (String) -> T): T {
        val url = server.newBuilder().addPathSegment("auth").addPathSegment(action).build()
        val request = Request.Builder().url(url).post(data.toString().toRequestBody(json)).build()
        return http.newCall(request).execute().use { response ->
            response.checkStatus("POST $action")
            result(response.body.string())
        }
    }
}
