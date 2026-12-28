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
import ru.gohasoft.wanderingtable.remoteui.authoring.NewsDetailPreview
import ru.gohasoft.wanderingtable.remoteui.authoring.NewsHeading
import ru.gohasoft.wanderingtable.remoteui.authoring.NewsLanguage
import ru.gohasoft.wanderingtable.remoteui.authoring.NewsPreview
import ru.gohasoft.wanderingtable.remoteui.authoring.NewsPreviews
import ru.gohasoft.wanderingtable.remoteui.authoring.NewsSource
import ru.gohasoft.wanderingtable.remoteui.authoring.toRemoteColor

private const val ORGANIZER_PHONE = "+7 322 888 22 08"

@NewsSource
val summerTournament = News(
    title = R.string.summer_title,
    content = R.string.summer_content,
    cover = R.drawable.trophy,
    nativeLanguage = NewsLanguage.RU,
    detail = { resources ->
        RemoteColumn(
            modifier = RemoteModifier.fillMaxWidth(),
            horizontalAlignment = RemoteAlignment.CenterHorizontally,
        ) {
            val description = resources.string(R.string.summer_trophy).rs
            RemoteImage(
                bitmap = resources.image(R.drawable.trophy, sizePx = 288),
                contentDescription = description,
                modifier = RemoteModifier.padding(bottom = 16.rdp).size(160.rdp)
                    .semantics { contentDescription = description },
            )
            NewsHeading(resources.title, resources.colors.onBackground.toRemoteColor())
            RemoteText(
                text = resources.content.rs,
                modifier = RemoteModifier.fillMaxWidth().padding(top = 16.rdp),
                fontSize = 18.rsp,
                color = resources.colors.onBackground.toRemoteColor(),
            )
            RemoteText(
                text = ORGANIZER_PHONE.rs,
                modifier = RemoteModifier.padding(top = 20.rdp, bottom = 8.rdp),
                fontSize = 16.rsp,
                color = resources.colors.onBackground.toRemoteColor(),
            )
            CallButton(resources, resources.string(R.string.summer_call), ORGANIZER_PHONE)
        }
    },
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
private fun SummerTournamentDetailPreview() = NewsDetailPreview(summerTournament)

@NewsPreviews
@Composable
private fun SummerTournamentPreview() = NewsPreview(summerTournament)
