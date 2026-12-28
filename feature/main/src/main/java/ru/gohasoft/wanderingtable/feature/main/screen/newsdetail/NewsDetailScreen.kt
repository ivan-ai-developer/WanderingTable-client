package ru.gohasoft.wanderingtable.feature.main.screen.newsdetail

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.dropUnlessResumed
import kotlinx.serialization.Serializable
import ru.gohasoft.wanderingtable.core.presentation.navigation.screen.compose.ComposableScreen
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.getText
import ru.gohasoft.wanderingtable.core.presentation.viewmodel.MviContent
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteActionHandler
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteDocument
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteUiPlayer
import ru.gohasoft.wanderingtable.core.remotecompose.rememberRemoteActionHandler
import ru.gohasoft.wanderingtable.core.uikit.components.appbar.BackTopBar
import ru.gohasoft.wanderingtable.core.uikit.components.state.LoadingState
import ru.gohasoft.wanderingtable.core.uikit.components.state.MessageState
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableSpacing
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableTheme
import ru.gohasoft.wanderingtable.core.uikit.theme.extendedColors
import ru.gohasoft.wanderingtable.feature.main.R
import ru.gohasoft.wanderingtable.feature.main.components.NewsDocumentContent
import ru.gohasoft.wanderingtable.feature.main.components.NewsImage
import ru.gohasoft.wanderingtable.feature.main.components.newsVariant
import ru.gohasoft.wanderingtable.feature.main.model.NewsItemUi

@Serializable
internal data class NewsDetailScreen(
    val newsId: String,
    val forceRefresh: Boolean = true,
) : ComposableScreen() {

    @Composable
    override fun Content() {
        val viewModel = hiltViewModel<NewsDetailViewModel, NewsDetailViewModel.Factory>(
            creationCallback = { factory -> factory.create(this) }
        )
        LifecycleResumeEffect(viewModel) {
            viewModel.onEvent(NewsDetailEvent.OnResume)
            onPauseOrDispose { }
        }
        MviContent(viewModel) { state ->
            NewsDetailContent(state, ::onEvent)
        }
    }
}

@Composable
internal fun NewsDetailContent(
    state: NewsDetailState,
    onEvent: (NewsDetailEvent) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        BackTopBar(
            onBack = dropUnlessResumed { onEvent(NewsDetailEvent.OnBackClick) },
            backContentDescription = stringResource(R.string.main_action_back),
            action = {
                if (state.canEdit) {
                    IconButton(onClick = dropUnlessResumed { onEvent(NewsDetailEvent.OnEditClick) }) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = stringResource(R.string.edit_news_title),
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            },
        )

        val news = state.news
        when {
            state.isLoading -> LoadingState()

            news == null -> MessageState(
                title = stringResource(R.string.news_detail_error_title),
                subtitle = state.error?.getText(),
                actionText = stringResource(R.string.main_action_retry),
                onActionClick = { onEvent(NewsDetailEvent.OnRetryClick) },
            )

            else -> {
                val variant = newsVariant(news.detailDocumentId)
                LaunchedEffect(variant) { variant?.let { onEvent(NewsDetailEvent.OnVariant(it)) } }
                NewsDocumentContent(
                    variant = variant,
                    state = state.document.takeIf { state.variant == variant },
                    loading = { LoadingState() },
                    fallback = { NewsDetailBody(news, null) },
                    remote = { document ->
                        val lifecycle = LocalLifecycleOwner.current.lifecycle
                        val actions = rememberRemoteActionHandler { link ->
                            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                                onEvent(NewsDetailEvent.OnNavigate(link))
                            }
                        }
                        NewsDetailBody(news, document, actions)
                    },
                )
            }
        }
    }
}

@Composable
private fun NewsDetailBody(
    news: NewsItemUi,
    document: RemoteDocument?,
    actions: RemoteActionHandler? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(WanderingTableSpacing.m),
        verticalArrangement = Arrangement.spacedBy(WanderingTableSpacing.m),
    ) {
        if (document != null) {
            RemoteUiPlayer(
                document = document,
                modifier = Modifier.fillMaxWidth(),
                actionHandler = actions,
            )
            return@Column
        }
        NewsImage(source = news.imageUrl)
        Text(
            modifier = Modifier.fillMaxWidth(),
            text = news.title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = news.byline.getText(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.extendedColors.caption,
        )
        Text(
            modifier = Modifier.fillMaxWidth(),
            text = news.content,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            lineHeight = 22.sp,
        )
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NewsDetailContentPreview() {
    WanderingTableTheme {
        NewsDetailContent(
            state = NewsDetailState(
                isLoading = false,
                canEdit = true,
                news = NewsItemUi(
                    id = "1",
                    title = "Spring Team Championship — Registration Open",
                    excerpt = "",
                    content = "Sign up in teams of 2 for our biggest tournament of the season. " +
                        "Matches run every weekend through August, with prizes for the top three.",
                    dateLabel = "Jul 14",
                    byline = TextResource.DynamicString("Posted July 14, 2026 · by the club"),
                ),
            ),
            onEvent = {},
        )
    }
}
