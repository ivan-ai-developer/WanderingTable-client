package ru.gohasoft.wanderingtable.remoteui.content

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.remote.creation.compose.layout.RemoteAlignment
import androidx.compose.remote.creation.compose.layout.RemoteColumn
import androidx.compose.remote.creation.compose.layout.RemoteComposable
import androidx.compose.remote.creation.compose.layout.RemoteImage
import androidx.compose.remote.creation.compose.layout.RemoteText
import androidx.compose.remote.creation.compose.modifier.RemoteModifier
import androidx.compose.remote.creation.compose.modifier.contentDescription
import androidx.compose.remote.creation.compose.modifier.fillMaxWidth
import androidx.compose.remote.creation.compose.modifier.padding
import androidx.compose.remote.creation.compose.modifier.semantics
import androidx.compose.remote.creation.compose.modifier.size
import androidx.compose.remote.creation.compose.state.rdp
import androidx.compose.remote.creation.compose.state.rs
import androidx.compose.remote.creation.compose.state.rsp
import androidx.compose.remote.creation.compose.text.RemoteTextAlign
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import ru.gohasoft.wanderingtable.remoteui.authoring.CardResources
import ru.gohasoft.wanderingtable.remoteui.authoring.News
import ru.gohasoft.wanderingtable.remoteui.authoring.NewsHeading
import ru.gohasoft.wanderingtable.remoteui.authoring.NewsPreview
import ru.gohasoft.wanderingtable.remoteui.authoring.NewsSource
import ru.gohasoft.wanderingtable.remoteui.authoring.toRemoteColor

@NewsSource
val saturdayCard = saturday(illustrated = false)

// Extra preview and device fixture. Only the original text card is an exportable news source.
val illustratedSaturday = saturday(illustrated = true)

private fun saturday(illustrated: Boolean) = News(
    title = R.string.saturday_title,
    content = R.string.saturday_excerpt,
) { resources ->
    SaturdayCard(resources, illustrated)
}

@Composable
@RemoteComposable
private fun SaturdayCard(resources: CardResources, illustrated: Boolean) {
    RemoteColumn(
        modifier = RemoteModifier.fillMaxWidth(),
        horizontalAlignment = RemoteAlignment.CenterHorizontally,
    ) {
        if (illustrated) {
            val logoDescription = resources.string(R.string.club_logo)
            RemoteImage(
                bitmap = resources.image(R.drawable.club_logo, sizePx = 128),
                contentDescription = logoDescription.rs,
                // In alpha26 RemoteImageNode stores the argument but only serializes modifiers.
                modifier = RemoteModifier.padding(bottom = 8.rdp).size(48.rdp)
                    .semantics { contentDescription = logoDescription.rs },
            )
        }
        NewsHeading(resources.title, resources.colors.onSurface.toRemoteColor())
        RemoteText(
            text = resources.content.rs,
            modifier = RemoteModifier.fillMaxWidth(),
            fontSize = 16.rsp,
            textAlign = RemoteTextAlign.Start,
            color = resources.colors.onSurfaceVariant.toRemoteColor(),
        )
    }
}

@Preview(name = "RU light", locale = "ru", widthDp = 352, heightDp = 140)
@Preview(name = "EN light", locale = "en", widthDp = 352, heightDp = 120)
@Preview(name = "RU dark", locale = "ru", uiMode = UI_MODE_NIGHT_YES, widthDp = 352, heightDp = 140)
@Preview(name = "EN dark", locale = "en", uiMode = UI_MODE_NIGHT_YES, widthDp = 352, heightDp = 120)
@Preview(name = "RU 280 dp", locale = "ru", widthDp = 280, heightDp = 280, fontScale = 1.5f)
@Composable
private fun SaturdayPreview() = NewsPreview(saturdayCard)

@Preview(name = "RU + logo", locale = "ru", widthDp = 352, heightDp = 196)
@Composable
private fun IllustratedPreview() = NewsPreview(illustratedSaturday)
