package ru.gohasoft.wanderingtable.remoteui.desktop

import okhttp3.Response

class PublicationFailure(message: String) : IllegalStateException(message)

fun Response.draftTag(): String =
    header("ETag")?.takeIf { it.matches(Regex("\"draft-[0-9]+\"")) }
        ?: throw PublicationFailure("Сервер не вернул версию черновика")

fun Response.checkStatus(step: String) {
    if (isSuccessful) return
    val reason = when (code) {
        401 -> if (step == "POST login") "Неверная почта или пароль" else "Сеанс истёк. Выполните вход заново"
        403 -> "Нужны роль CLUB_MANAGER и права владельца документа" +
            if (step == "POST publish-news") ". Для создания новости нужна также NEWS_CREATOR" else ""
        404 -> "Документ, связанная новость или метод публикации недоступны. Проверьте версию сервера"
        409, 412 -> "Конфликт версий документа или новости. Проверьте изменения на сервере. Автоматическая перезапись отключена"
        400, 413 -> "Сервер отклонил данные. Проверьте ресурсы и формат документа"
        in 300..399 -> "Переадресация запрещена. Укажите конечный адрес сервера"
        else -> "Не удалось выполнить запрос"
    }
    throw PublicationFailure("$step — HTTP $code. $reason")
}
