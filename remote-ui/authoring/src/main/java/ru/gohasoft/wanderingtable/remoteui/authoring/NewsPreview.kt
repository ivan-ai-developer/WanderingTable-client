package ru.gohasoft.wanderingtable.remoteui.authoring

import android.content.Context
import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.remote.tooling.preview.RemoteDocumentPreview
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.runBlocking
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableRadius
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableSpacing
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableTheme
import ru.gohasoft.wanderingtable.core.uikit.theme.extendedColors

@Preview(name = "RU light", locale = "ru")
@Preview(name = "EN light", locale = "en")
@Preview(name = "RU dark", locale = "ru", uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "EN dark", locale = "en", uiMode = UI_MODE_NIGHT_YES)
annotation class NewsPreviews

@Composable
fun NewsDetailPreview(news: News) = DocumentPreview(news) { context, dark ->
    captureNewsDetail(context, news, dark)
}

@Composable
fun NewsPreview(news: News) = DocumentPreview(news, card = true) { context, dark ->
    captureNews(context, news, dark)
}

@Composable
fun DocumentPreview(
    key: Any,
    card: Boolean = false,
    capture: suspend (Context, Boolean) -> ByteArray,
) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val document = remember(context, LocalConfiguration.current, dark, key) {
        runBlocking { capture(context, dark) }
    }
    WanderingTableTheme(darkTheme = dark) {
        // Studio flags both overloads in alpha26. Only the RemoteDocument overload is restricted.
        @Suppress("RestrictedApi")
        RemoteDocumentPreview(
            document = document,
            modifier = if (card) {
                Modifier.background(MaterialTheme.extendedColors.tint, RoundedCornerShape(WanderingTableRadius.l))
                    .padding(WanderingTableSpacing.m)
            } else {
                Modifier.background(MaterialTheme.colorScheme.background).padding(WanderingTableSpacing.l)
            },
        )
    }
}
