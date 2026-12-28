package ru.gohasoft.wanderingtable.feature.main.screen.shell.content.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ru.gohasoft.wanderingtable.core.domain.model.remoteui.RemoteUiVariant
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteUiPlayer
import ru.gohasoft.wanderingtable.core.uikit.components.card.NewsCard
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableRadius
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableSpacing
import ru.gohasoft.wanderingtable.core.uikit.theme.extendedColors
import ru.gohasoft.wanderingtable.feature.main.components.NewsDocumentContent
import ru.gohasoft.wanderingtable.feature.main.components.NewsDocumentState
import ru.gohasoft.wanderingtable.feature.main.components.NewsImage
import ru.gohasoft.wanderingtable.feature.main.components.newsVariant
import ru.gohasoft.wanderingtable.feature.main.model.NewsItemUi

@Composable
internal fun FeedNewsCard(
    item: NewsItemUi,
    cards: Map<RemoteUiVariant, NewsDocumentState>,
    onEvent: (HomeEvent) -> Unit,
) {
    val onClick = { onEvent(HomeEvent.OnNewsClick(item.id)) }
    val variant = newsVariant(item.cardDocumentId)
    if (variant != null) {
        DisposableEffect(variant) {
            onEvent(HomeEvent.OnCardShown(variant))
            onDispose { onEvent(HomeEvent.OnCardHidden(variant)) }
        }
    }

    val surface = Modifier.fillMaxWidth()
        .background(MaterialTheme.extendedColors.tint, RoundedCornerShape(WanderingTableRadius.l))
    val openPost = Modifier.clickable(role = Role.Button, onClick = onClick)
        .semantics { contentDescription = listOf(item.title, item.excerpt, item.dateLabel).joinToString() }
    NewsDocumentContent(
        variant = variant,
        state = variant?.let(cards::get),
        loading = {
            Box(surface.height(128.dp).then(openPost), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            }
        },
        fallback = {
            NewsCard(
                modifier = Modifier.fillMaxWidth(),
                title = item.title,
                excerpt = item.excerpt,
                date = item.dateLabel,
                cover = { NewsImage(source = item.imageUrl, thumbnail = true) },
                onClick = onClick,
            )
        },
        remote = { document ->
            Box(surface) {
                RemoteUiPlayer(
                    document = document,
                    modifier = Modifier.fillMaxWidth().padding(WanderingTableSpacing.m).clearAndSetSemantics {},
                )
                // The native overlay owns all clicks, including those over an interactive node.
                Box(Modifier.matchParentSize().then(openPost))
            }
        },
    )
}
