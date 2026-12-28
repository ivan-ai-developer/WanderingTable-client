package ru.gohasoft.wanderingtable.remoteui.authoring

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.remote.creation.compose.layout.RemoteComposable
import androidx.compose.runtime.Composable
import androidx.compose.remote.creation.compose.capture.RemoteCreationDisplayInfo
import androidx.compose.remote.creation.compose.capture.RemoteDensity
import androidx.compose.remote.creation.compose.capture.RemoteDensityBehavior
import androidx.compose.remote.creation.compose.capture.captureSingleRemoteDocument
import androidx.compose.remote.creation.compose.state.RemoteColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableDarkColorScheme
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableLightColorScheme

private val display = RemoteCreationDisplayInfo(
    width = 320,
    height = 240,
    densityDpi = 160,
    densityBehavior = RemoteDensityBehavior.Dp,
)

fun Color.toRemoteColor() = RemoteColor(toArgb())

/** Preview and local export use the same display. Width and font scale belong to the reader. */
suspend fun captureNewsDetail(
    context: Context,
    news: News,
    dark: Boolean,
    onString: (Int) -> Unit = {},
): ByteArray = captureNews(context, news.copy(card = requireNotNull(news.detail)), dark, onString)

suspend fun captureNews(
    context: Context,
    news: News,
    dark: Boolean,
    onString: (Int) -> Unit = {},
): ByteArray = capture(context, dark) { colors ->
    news.card(CardResources(context, news, colors, onString))
}

suspend fun captureScreen(
    context: Context,
    dark: Boolean,
    onString: (Int) -> Unit = {},
    content: @Composable @RemoteComposable (DocumentResources) -> Unit,
): ByteArray = capture(context, dark) { colors ->
    content(DocumentResources(context, colors, onString))
}

private suspend fun capture(
    context: Context,
    dark: Boolean,
    content: @Composable @RemoteComposable (ColorScheme) -> Unit,
): ByteArray {
    val colors = if (dark) WanderingTableDarkColorScheme else WanderingTableLightColorScheme
    return captureSingleRemoteDocument(
        context = context,
        creationDisplayInfo = display,
        density = RemoteDensity.Host,
    ) {
        content(colors)
    }.bytes
}
