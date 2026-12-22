package ru.gohasoft.wanderingtable.feature.main.screen.createrequest

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.OutlinedTextField
import ru.gohasoft.wanderingtable.feature.main.mapper.timeRangeLabel
import ru.gohasoft.wanderingtable.feature.main.mapper.toDateTimeLabel
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.getText
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableSpacing
import ru.gohasoft.wanderingtable.feature.main.R

/**
 * The three pickers Create Request opens. They are platform dialogs rather than kit components:
 * date and time entry is exactly the place where the system's own affordances beat a custom one.
 */
@Composable
internal fun CreateRequestPickers(
    state: CreateRequestState,
    onEvent: (CreateRequestEvent) -> Unit,
) {
    if (state.isDatePickerVisible) {
        StartDatePicker(
            selectedEpochMillis = state.start.atZone(ZoneId.systemDefault()).toLocalDate()
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            onPicked = { epochMillis -> onEvent(CreateRequestEvent.OnDatePicked(epochMillis)) },
            onDismiss = { onEvent(CreateRequestEvent.OnDatePickerDismissed) },
        )
    }
    if (state.isTimePickerVisible) {
        StartTimePicker(
            selectedTime = state.startTime,
            onPicked = { hour, minute -> onEvent(CreateRequestEvent.OnTimePicked(hour, minute)) },
            onDismiss = { onEvent(CreateRequestEvent.OnTimePickerDismissed) },
        )
    }
    state.customMinutes?.let { input ->
        val minutes = input.toIntOrNull()?.takeIf { it > 0 }
        val dismiss = { onEvent(CreateRequestEvent.CustomDuration(null)) }
        AlertDialog(
            onDismissRequest = dismiss,
            title = { Text(stringResource(R.string.booking_duration)) },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { onEvent(CreateRequestEvent.CustomDuration(it)) },
                    singleLine = true,
                    isError = minutes == null,
                    label = { Text(stringResource(R.string.booking_minutes_field)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = minutes != null,
                    onClick = { minutes?.let { onEvent(CreateRequestEvent.DurationSelected(it)) } },
                ) { Text(stringResource(R.string.main_action_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = dismiss) { Text(stringResource(R.string.main_action_cancel)) }
            },
        )
    }
    if (state.isTablePickerVisible) {
        TablePicker(state, onEvent)
    }
}

@Composable
internal fun StartDatePicker(
    selectedEpochMillis: Long,
    onPicked: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = selectedEpochMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { pickerState.selectedDateMillis?.let(onPicked) ?: onDismiss() },
            ) {
                Text(stringResource(R.string.main_action_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.main_action_cancel))
            }
        },
    ) {
        DatePicker(state = pickerState)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StartTimePicker(
    selectedTime: LocalTime,
    onPicked: (hour: Int, minute: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val pickerState = rememberTimePickerState(
        initialHour = selectedTime.hour,
        initialMinute = selectedTime.minute,
        is24Hour = true,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onPicked(pickerState.hour, pickerState.minute) }) {
                Text(stringResource(R.string.main_action_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.main_action_cancel))
            }
        },
        text = { TimePicker(state = pickerState) },
    )
}

/**
 * Each toggle updates the draft, never the server. Publication reserves the entire set.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TablePicker(
    state: CreateRequestState,
    onEvent: (CreateRequestEvent) -> Unit,
) {
    val dismiss = { onEvent(CreateRequestEvent.OnTablePickerDismissed) }
    ModalBottomSheet(
        onDismissRequest = dismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.navigationBarsPadding().padding(horizontal = WanderingTableSpacing.l),
            verticalArrangement = Arrangement.spacedBy(WanderingTableSpacing.s),
        ) {
            Text(
                text = stringResource(R.string.create_request_table_picker_title),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(R.string.booking_range, state.start.toDateTimeLabel(), state.end.toDateTimeLabel()),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.tables_picker_hint),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (state.selectionChanged) {
                Text(stringResource(R.string.tables_changed), color = MaterialTheme.colorScheme.error)
            }
            if (state.tablesLoading) CircularProgressIndicator()
            state.tableError?.let { Text(it.getText(), color = MaterialTheme.colorScheme.error) }
            when {
                state.tables.isEmpty() && (state.tablesLoading || state.tableError != null) -> Unit
                state.tables.isEmpty() -> Text(stringResource(R.string.tables_none_free))
                else -> LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    contentPadding = PaddingValues(vertical = WanderingTableSpacing.s),
                ) {
                    if (state.tables.none { it.reservations.isEmpty() }) {
                        item { Text(stringResource(R.string.tables_none_free)) }
                    }
                    items(state.tables, key = { it.id }) { table ->
                        val enabled = !state.tablesLoading && state.tableError == null && table.reservations.isEmpty()
                        val checked = enabled && table.id in state.tableIds
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .toggleable(checked, enabled = enabled, role = Role.Checkbox) {
                                    onEvent(CreateRequestEvent.OnTablePicked(table.id))
                                }
                                .padding(vertical = WanderingTableSpacing.s),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(WanderingTableSpacing.m),
                        ) {
                            Checkbox(checked = checked, enabled = enabled, onCheckedChange = null)
                            Column {
                                val colors = MaterialTheme.colorScheme
                                Text(
                                    text = table.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (enabled) colors.onSurface else colors.onSurfaceVariant,
                                )
                                if (table.description.isNotBlank()) {
                                    Text(
                                        text = table.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                                table.reservations.forEach { booking ->
                                    val day = state.start.atZone(ZoneId.systemDefault()).toLocalDate()
                                    Text(
                                        text = stringResource(
                                            if (booking.maintenance) R.string.table_picker_maintenance
                                            else R.string.table_picker_busy,
                                            booking.timeRangeLabel(day),
                                        ),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(
                    enabled = !state.tablesLoading,
                    onClick = { onEvent(CreateRequestEvent.OnTableFieldClick) },
                ) { Text(stringResource(R.string.tables_refresh)) }
                if (state.tableIds.isNotEmpty()) {
                    TextButton(onClick = { onEvent(CreateRequestEvent.OnClearTables) }) {
                        Text(stringResource(R.string.tables_clear))
                    }
                }
                TextButton(onClick = dismiss) { Text(stringResource(R.string.tables_done)) }
            }
        }
    }
}
