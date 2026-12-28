package ru.gohasoft.wanderingtable.remoteui.authoring

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.ColorScheme
import androidx.compose.remote.creation.compose.layout.RemoteComposable
import androidx.compose.remote.creation.compose.state.RemoteImageBitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

/** Mark one top-level News property per author file. KSP records its source path. */
@Target(AnnotationTarget.PROPERTY)
@Retention(AnnotationRetention.SOURCE)
annotation class NewsSource

enum class NewsLanguage(val tag: String) {
    EN("en"),
    RU("ru"),
}

/** Native fields are independent of the card. Only the native note uses [nativeLanguage]. */
data class News(
    @param:StringRes val title: Int,
    @param:StringRes val content: Int,
    @param:DrawableRes val cover: Int? = null,
    val nativeLanguage: NewsLanguage = NewsLanguage.EN,
    val cardDocumentId: String? = null,
    val detail: (@Composable @RemoteComposable (CardResources) -> Unit)? = null,
    val card: @Composable @RemoteComposable (CardResources) -> Unit,
)

class CardResources internal constructor(
    context: Context,
    private val news: News,
    colors: ColorScheme,
    onString: (Int) -> Unit,
) : DocumentResources(context, colors, onString) {
    val title: String get() = string(news.title)
    val content: String get() = string(news.content)
}

open class DocumentResources internal constructor(
    private val context: Context,
    val colors: ColorScheme,
    private val onString: (Int) -> Unit,
) {
    fun string(@StringRes id: Int, vararg args: Any): String {
        onString(id)
        return if (args.isEmpty()) context.getString(id) else context.getString(id, *args)
    }

    fun image(@DrawableRes id: Int): RemoteImageBitmap =
        RemoteImageBitmap(requireNotNull(context.getDrawable(id)).toBitmap().asImageBitmap())

    fun image(@DrawableRes id: Int, sizePx: Int): RemoteImageBitmap {
        val drawable = requireNotNull(context.getDrawable(id))
        return RemoteImageBitmap(drawable.toBitmap(sizePx, sizePx).asImageBitmap())
    }
}
