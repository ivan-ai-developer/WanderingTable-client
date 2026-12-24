package ru.gohasoft.wanderingtable.feature.main.screen.shell.content.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import ru.gohasoft.wanderingtable.core.domain.model.remoteui.RemoteUiVariant
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteDocument
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteDocumentSource
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteUiPlayer
import ru.gohasoft.wanderingtable.core.uikit.components.card.NewsCard
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableRadius
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableSpacing
import ru.gohasoft.wanderingtable.core.uikit.theme.extendedColors
import ru.gohasoft.wanderingtable.feature.main.components.NewsImage
import ru.gohasoft.wanderingtable.feature.main.model.NewsItemUi

@Composable
internal fun FeedNewsCard(
    item: NewsItemUi,
    cards: Map<RemoteUiVariant, RemoteDocumentSource>,
    onEvent: (HomeEvent) -> Unit,
) {
    val onClick = { onEvent(HomeEvent.OnNewsClick(item.id)) }
    val id = item.cardDocumentId
    val document = if (id.isNullOrBlank() || id == RemoteUiVariant.SUPPORT) null else {
        val variant = RemoteUiVariant(id, LocalConfiguration.current.locales[0].toLanguageTag(), isSystemInDarkTheme())
        DisposableEffect(variant) {
            onEvent(HomeEvent.OnCardShown(variant))
            onDispose { onEvent(HomeEvent.OnCardHidden(variant)) }
        }
        cards[variant]?.let { source ->
            key(source) {
                val player by produceState<RemoteDocument?>(null, source) { value = source.newDocument() }
                player
            }
        }
    }

    if (document == null) {
        NewsCard(
            modifier = Modifier.fillMaxWidth(),
            title = item.title,
            excerpt = item.excerpt,
            date = item.dateLabel,
            cover = { NewsImage(source = item.imageUrl, thumbnail = true) },
            onClick = onClick,
        )
    } else {
        Box(
            Modifier.fillMaxWidth()
                .background(MaterialTheme.extendedColors.tint, RoundedCornerShape(WanderingTableRadius.l)),
        ) {
            RemoteUiPlayer(
                document = document,
                modifier = Modifier.fillMaxWidth().padding(WanderingTableSpacing.m).clearAndSetSemantics {},
            )
            // A card has one native action, even when its remote layout contains an interactive node.
            Box(
                Modifier.matchParentSize()
                    .clickable(role = Role.Button, onClick = onClick)
                    .semantics { contentDescription = listOf(item.title, item.excerpt, item.dateLabel).joinToString() },
            )
        }
    }
}
