package ru.gohasoft.wanderingtable.feature.main.screen.gamehistory

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.dropUnlessResumed
import kotlinx.serialization.Serializable
import ru.gohasoft.wanderingtable.core.presentation.navigation.screen.compose.ComposableScreen
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.getText
import ru.gohasoft.wanderingtable.core.presentation.viewmodel.MviContent
import ru.gohasoft.wanderingtable.core.uikit.components.appbar.BackTopBar
import ru.gohasoft.wanderingtable.core.uikit.components.card.ListCard
import ru.gohasoft.wanderingtable.core.uikit.components.state.LoadingState
import ru.gohasoft.wanderingtable.core.uikit.components.state.MessageState
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableSpacing
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableTheme
import ru.gohasoft.wanderingtable.feature.main.R
import ru.gohasoft.wanderingtable.feature.main.model.GameHistoryItemUi

@Serializable
internal data class GameHistoryScreen(val userId: String) : ComposableScreen() {
    @Composable
    override fun Content() {
        val viewModel = hiltViewModel<GameHistoryViewModel, GameHistoryViewModel.Factory>(
            creationCallback = { it.create(this) }
        )
        MviContent(viewModel) { state ->
            GameHistoryContent(state, ::onEvent)
        }
    }
}

@Composable
internal fun GameHistoryContent(
    state: GameHistoryState,
    onEvent: (GameHistoryEvent) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        BackTopBar(
            onBack = dropUnlessResumed { onEvent(GameHistoryEvent.OnBackClick) },
            title = stringResource(R.string.game_history_title),
            backContentDescription = stringResource(R.string.main_action_back),
        )
        if (state.isLoading) {
            LoadingState(Modifier.fillMaxSize())
            return@Column
        }
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { onEvent(GameHistoryEvent.OnRefresh) },
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(WanderingTableSpacing.m),
                verticalArrangement = Arrangement.spacedBy(WanderingTableSpacing.s),
            ) {
                if (state.error != null) {
                    item {
                        MessageState(
                            title = stringResource(R.string.game_history_error),
                            subtitle = state.error.getText(),
                            actionText = stringResource(R.string.main_action_retry),
                            onActionClick = { onEvent(GameHistoryEvent.OnRetryClick) },
                        )
                    }
                } else if (state.games.isEmpty() && state.nextPage == null) {
                    item {
                        MessageState(
                            title = stringResource(R.string.game_history_empty),
                            subtitle = stringResource(R.string.game_history_empty_hint),
                        )
                    }
                }

                items(state.games, key = GameHistoryItemUi::id) { game ->
                    ListCard(
                        modifier = Modifier.fillMaxWidth(),
                        title = game.title,
                        hostLine = game.eventTitle,
                        meta = stringResource(
                            R.string.game_history_meta,
                            game.dateTime,
                            pluralStringResource(R.plurals.game_history_players, game.players, game.players),
                        ),
                        badgeText = if (game.isTournamentGame) stringResource(R.string.event_type_tournament_game) else null,
                        onClick = dropUnlessResumed { onEvent(GameHistoryEvent.OnGameClick(game.id)) },
                    )
                }

                val nextPage = state.nextPage
                if (nextPage != null && !state.isRefreshing) {
                    item(key = "next-page-$nextPage") {
                        if (state.nextPageError != null) {
                            MessageState(
                                title = stringResource(R.string.game_history_more_error),
                                subtitle = state.nextPageError.getText(),
                                actionText = stringResource(R.string.main_action_retry),
                                onActionClick = { onEvent(GameHistoryEvent.OnLoadPage(nextPage)) },
                            )
                        } else {
                            // LazyColumn composes this footer as the player reaches the last rows.
                            LaunchedEffect(nextPage) { onEvent(GameHistoryEvent.OnLoadPage(nextPage)) }
                            LoadingState()
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun GameHistoryPreview() {
    WanderingTableTheme {
        GameHistoryContent(
            state = GameHistoryState(
                isLoading = false,
                games = listOf(
                    GameHistoryItemUi("1", "Wingspan", "Friday at the club", "Dec 18, 2026, 19:00", 4, false),
                    GameHistoryItemUi("2", "Chess", "Round 3", "Dec 12, 2026, 14:30", 2, true),
                ),
            ),
            onEvent = {},
        )
    }
}
