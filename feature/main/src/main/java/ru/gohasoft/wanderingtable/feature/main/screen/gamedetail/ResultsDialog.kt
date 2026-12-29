package ru.gohasoft.wanderingtable.feature.main.screen.gamedetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.getText
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableSpacing
import ru.gohasoft.wanderingtable.domain.game.model.catalog.GameResultType
import ru.gohasoft.wanderingtable.domain.game.model.event.PlayerOutcome
import ru.gohasoft.wanderingtable.feature.main.R

@Composable
internal fun ResultsDialog(state: GameDetailState, onEvent: (GameDetailEvent) -> Unit) {
    val type = state.resultType ?: return
    val enabled = !state.isActionInProgress
    AlertDialog(
        onDismissRequest = { onEvent(GameDetailEvent.OnDismissResults) },
        title = { Text(stringResource(R.string.play_results)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(WanderingTableSpacing.m),
            ) {
                state.players.forEach { player ->
                    val value = state.entries[player.id].orEmpty()
                    Column {
                        Text(player.name.getText(), style = MaterialTheme.typography.titleMedium)
                        if (type == GameResultType.WIN_LOSS) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(WanderingTableSpacing.s)) {
                                PlayerOutcome.entries.forEach { outcome ->
                                    val label = when (outcome) {
                                        PlayerOutcome.WIN -> R.string.play_win
                                        PlayerOutcome.LOSS -> R.string.play_loss
                                        PlayerOutcome.DRAW -> R.string.play_draw
                                    }
                                    FilterChip(
                                        selected = value == outcome.name,
                                        enabled = enabled,
                                        onClick = {
                                            onEvent(GameDetailEvent.OnResultChanged(player.id, outcome.name))
                                        },
                                        label = { Text(stringResource(label)) },
                                    )
                                }
                            }
                        } else {
                            val points = type == GameResultType.POINTS
                            val number = value.toIntOrNull()
                            OutlinedTextField(
                                modifier = Modifier.fillMaxWidth(),
                                value = value,
                                enabled = enabled,
                                onValueChange = { onEvent(GameDetailEvent.OnResultChanged(player.id, it)) },
                                singleLine = true,
                                isError = value.isNotEmpty() && (number == null || (!points && number < 1)),
                                label = { Text(stringResource(if (points) R.string.play_score else R.string.play_place)) },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = if (points) KeyboardType.Text else KeyboardType.Number,
                                ),
                            )
                        }
                    }
                }
                state.submitError?.let { Text(it.getText(), color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(
                enabled = enabled && state.results() != null,
                onClick = { onEvent(GameDetailEvent.OnSubmitResults) },
            ) { Text(stringResource(R.string.play_confirm)) }
        },
        dismissButton = {
            TextButton(enabled = enabled, onClick = { onEvent(GameDetailEvent.OnDismissResults) }) {
                Text(stringResource(R.string.play_back))
            }
        },
    )
}
