package ru.gohasoft.wanderingtable.feature.main.screen.gamedetail

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import ru.gohasoft.wanderingtable.core.domain.model.event.GameEventStatus
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import kotlinx.serialization.Serializable
import ru.gohasoft.wanderingtable.core.presentation.navigation.screen.compose.ComposableScreen
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.getText
import ru.gohasoft.wanderingtable.core.presentation.viewmodel.MviContent
import ru.gohasoft.wanderingtable.core.uikit.components.appbar.BackTopBar
import ru.gohasoft.wanderingtable.core.uikit.components.avatar.RoundedSquareAvatar
import ru.gohasoft.wanderingtable.core.uikit.components.avatar.RoundedSquareAvatarSize
import ru.gohasoft.wanderingtable.core.uikit.components.badge.TagBadge
import ru.gohasoft.wanderingtable.core.uikit.components.badge.TagBadgeVariant
import ru.gohasoft.wanderingtable.core.uikit.components.button.PrimaryButton
import ru.gohasoft.wanderingtable.core.uikit.components.list.DetailRow
import ru.gohasoft.wanderingtable.core.uikit.components.state.LoadingState
import ru.gohasoft.wanderingtable.core.uikit.components.state.MessageState
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableSpacing
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableTheme
import ru.gohasoft.wanderingtable.core.uikit.theme.extendedColors
import ru.gohasoft.wanderingtable.feature.main.R

@Serializable
internal data class GameDetailScreen(val eventId: String) : ComposableScreen() {

    @Composable
    override fun Content() {
        val viewModel = hiltViewModel<GameDetailViewModel, GameDetailViewModel.Factory>(
            creationCallback = { factory -> factory.create(this) }
        )
        LifecycleResumeEffect(viewModel) {
            viewModel.onEvent(GameDetailEvent.OnResume)
            onPauseOrDispose { }
        }
        MviContent(viewModel) { state ->
            GameDetailContent(state, ::onEvent)
        }
    }
}

@Composable
internal fun MemberAvatar(initials: String, jpeg: ByteArray?, modifier: Modifier = Modifier) {
    val photo = if (jpeg == null) null else key(jpeg) {
        val context = LocalContext.current
        val size = with(LocalDensity.current) { RoundedSquareAvatarSize.roundToPx() }
        val request = remember(context, size) {
            ImageRequest.Builder(context).data(jpeg).size(size).build()
        }
        val painter = rememberAsyncImagePainter(request)
        val state = painter.state.collectAsStateWithLifecycle().value
        painter.takeIf { state is AsyncImagePainter.State.Success }
    }
    RoundedSquareAvatar(initials = initials, photo = photo, modifier = modifier)
}

@Composable
private fun GameDetailContent(
    state: GameDetailState,
    onEvent: (GameDetailEvent) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        BackTopBar(
            onBack = { onEvent(GameDetailEvent.OnBackClick) },
            backContentDescription = stringResource(R.string.main_action_back),
        )

        when {
            state.isLoading -> LoadingState()

            !state.isLoaded -> MessageState(
                title = stringResource(R.string.game_detail_error_title),
                subtitle = state.error?.getText(),
                actionText = stringResource(R.string.main_action_retry),
                onActionClick = { onEvent(GameDetailEvent.OnRetryClick) },
            )

            else -> PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { onEvent(GameDetailEvent.OnRefresh) },
                modifier = Modifier.fillMaxSize(),
            ) {
                GameDetailBody(state = state, onEvent = onEvent)
            }
        }
    }
}

@Composable
private fun GameDetailBody(
    state: GameDetailState,
    onEvent: (GameDetailEvent) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(WanderingTableSpacing.m),
        verticalArrangement = Arrangement.spacedBy(WanderingTableSpacing.m),
    ) {
        state.eventTypeLabel?.let { label ->
            TagBadge(text = label.getText(), variant = TagBadgeVariant.Gold)
        }
        state.skillLabel?.let { skill ->
            TagBadge(text = skill.getText(), variant = TagBadgeVariant.Gold)
        }
        Text(
            modifier = Modifier.fillMaxWidth(),
            text = state.title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(WanderingTableSpacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MemberAvatar(state.hostInitials, state.avatars[state.hostId])
            Text(
                text = state.hostLine?.getText().orEmpty(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        state.dateTimeLabel?.let { dateTime ->
            DetailRow(
                label = stringResource(R.string.game_detail_label_date_time),
                value = dateTime,
            )
        }
        if (!state.isCompetition || state.tableNames.isNotEmpty()) {
            DetailRow(
                label = stringResource(
                    if (state.tableNames.size > 1) R.string.club_tables else R.string.game_detail_label_table,
                ),
                value = state.tableNames.joinToString(", ").ifEmpty {
                    state.tableNumber?.toString() ?: stringResource(R.string.game_detail_table_unknown)
                },
            )
        }
        state.playersLabel?.let { players ->
            DetailRow(
                label = stringResource(R.string.game_detail_label_players),
                value = players.getText(),
            )
        }

        state.players.forEach { player ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(WanderingTableSpacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MemberAvatar(player.initials, state.avatars[player.id])
                Column(modifier = Modifier.weight(1f)) {
                    Text(player.name.getText(), style = MaterialTheme.typography.titleMedium)
                    player.level?.let {
                        Text(
                            text = it.getText(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.extendedColors.caption,
                        )
                    }
                }
                player.winRateLabel?.let {
                    Text(
                        text = it.getText(),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }

        state.note?.let { note ->
            DetailRow(label = stringResource(R.string.game_detail_label_note), value = note)
        }

        Spacer(modifier = Modifier.weight(1f))

        if (state.showStart) {
            if (state.missingPlayers > 0) {
                Text(
                    text = stringResource(R.string.play_missing, state.missingPlayers),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Button(
                modifier = Modifier.fillMaxWidth(),
                enabled = state.canStart,
                onClick = { onEvent(GameDetailEvent.OnStartClick) },
            ) { Text(stringResource(R.string.play_start)) }
        }

        if (state.showFinish && !state.isActionInProgress) {
            if (state.resultType == null || state.players.isEmpty()) {
                TextButton(enabled = !state.isBusy, onClick = { onEvent(GameDetailEvent.OnRetryClick) }) {
                    Text(stringResource(R.string.play_retry))
                }
            } else {
                PrimaryButton(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isBusy,
                    text = stringResource(R.string.play_finish),
                    onClick = { onEvent(GameDetailEvent.OnFinishClick) },
                )
            }
        }
        if (state.editingResults) {
            ResultsDialog(state, onEvent)
        }

        val actionLabel = state.action.labelRes(state.isCompetition)
        if (state.showStart && state.action == GameDetailAction.CANCEL) {
            TextButton(
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isBusy,
                onClick = { onEvent(GameDetailEvent.OnPrimaryActionClick) },
            ) { Text(stringResource(R.string.game_detail_cancel_action), color = MaterialTheme.colorScheme.error) }
        } else if (actionLabel != null && !state.isActionInProgress) {
            PrimaryButton(
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isBusy,
                text = stringResource(actionLabel),
                onClick = { onEvent(GameDetailEvent.OnPrimaryActionClick) },
            )
        }
        if (state.isActionInProgress) {
            LoadingState()
        }
        if (state.action == GameDetailAction.NONE && !state.showFinish && !state.showStart) {
            Text(
                text = stringResource(
                    when (state.status) {
                        GameEventStatus.IN_PROGRESS -> R.string.play_running
                        GameEventStatus.FINISHED -> R.string.play_finished
                        GameEventStatus.CANCELLED -> R.string.play_cancelled
                        else -> if (state.isCompetition) R.string.event_detail_no_action else R.string.game_detail_no_action
                    },
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.extendedColors.caption,
            )
        }
    }
}

private fun GameDetailAction.labelRes(isCompetition: Boolean): Int? {
    if (isCompetition) {
        return when (this) {
            GameDetailAction.NONE -> null
            GameDetailAction.JOIN -> R.string.event_detail_join
            GameDetailAction.LEAVE -> R.string.event_detail_leave
            GameDetailAction.CANCEL -> R.string.event_detail_cancel
        }
    }
    return when (this) {
        GameDetailAction.NONE -> null
        GameDetailAction.JOIN -> R.string.games_join_action
        GameDetailAction.LEAVE -> R.string.game_detail_leave_action
        GameDetailAction.CANCEL -> R.string.game_detail_cancel_action
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun GameDetailContentPreview() {
    WanderingTableTheme {
        GameDetailContent(
            state = GameDetailState(
                isLoading = false,
                title = "Settlers of Catan",
                hostLine = TextResource.DynamicString("Hosted by a club member"),
                hostInitials = "?",
                skillLabel = TextResource.DynamicString("Any level"),
                dateTimeLabel = "Sat, Jul 12 · 19:00",
                tableNumber = 3,
                playersLabel = TextResource.DynamicString("1 of 2 joined"),
                players = listOf(PlayerUi(TextResource.DynamicString("Alex"), "A", null, TextResource.DynamicString("67%"), "preview")),
                note = "Beginners welcome — happy to walk through the rules.",
                action = GameDetailAction.JOIN,
            ),
            onEvent = {},
        )
    }
}
