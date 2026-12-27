package ru.gohasoft.wanderingtable.remoteui.content

import androidx.compose.remote.creation.compose.layout.RemoteAlignment
import androidx.compose.remote.creation.compose.layout.RemoteColumn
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
import ru.gohasoft.wanderingtable.remoteui.authoring.News
import ru.gohasoft.wanderingtable.remoteui.authoring.NewsHeading
import ru.gohasoft.wanderingtable.remoteui.authoring.NewsLanguage
import ru.gohasoft.wanderingtable.remoteui.authoring.NewsPreview
import ru.gohasoft.wanderingtable.remoteui.authoring.NewsPreviews
import ru.gohasoft.wanderingtable.remoteui.authoring.NewsSource
import ru.gohasoft.wanderingtable.remoteui.authoring.toRemoteColor

@NewsSource
val summerTournament = News(
    title = R.string.summer_title,
    content = R.string.summer_content,
    cover = R.drawable.trophy,
    nativeLanguage = NewsLanguage.RU,
) { resources ->
    RemoteColumn(
        modifier = RemoteModifier.fillMaxWidth(),
        horizontalAlignment = RemoteAlignment.CenterHorizontally,
    ) {
        val description = resources.string(R.string.summer_trophy).rs
        RemoteImage(
            bitmap = resources.image(R.drawable.trophy, sizePx = 144),
            contentDescription = description,
            modifier = RemoteModifier.padding(bottom = 8.rdp).size(96.rdp)
                .semantics { contentDescription = description },
        )
        NewsHeading(resources.title, resources.colors.onSurface.toRemoteColor())
        RemoteText(
            text = resources.string(R.string.summer_caption).rs,
            modifier = RemoteModifier.fillMaxWidth(),
            fontSize = 16.rsp,
            textAlign = RemoteTextAlign.Center,
            color = resources.colors.onSurfaceVariant.toRemoteColor(),
        )
    }
}

@NewsPreviews
@Composable
private fun SummerTournamentPreview() = NewsPreview(summerTournament)
