package ru.gohasoft.wanderingtable.feature.main.screen.clubadmin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import ru.gohasoft.wanderingtable.feature.main.screen.createrequest.StartDatePicker
import ru.gohasoft.wanderingtable.feature.main.screen.createrequest.StartTimePicker
import ru.gohasoft.wanderingtable.feature.main.mapper.toTimeFieldLabel
import ru.gohasoft.wanderingtable.feature.main.mapper.timeRangeLabel
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import kotlinx.serialization.Serializable
import ru.gohasoft.wanderingtable.core.domain.model.event.ClubTable
import ru.gohasoft.wanderingtable.core.presentation.navigation.screen.compose.ComposableScreen
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.getText
import ru.gohasoft.wanderingtable.core.presentation.viewmodel.MviContent
import ru.gohasoft.wanderingtable.core.uikit.components.appbar.BackTopBar
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableSpacing
import ru.gohasoft.wanderingtable.feature.main.R

@Serializable
internal data object TableAdminScreen : ComposableScreen() {
    @Composable
    override fun Content() {
        MviContent(hiltViewModel<TableAdminViewModel>()) { state ->
            TableAdminContent(state, ::onEvent)
        }
    }
}

@Composable
private fun TableAdminContent(state: TableAdminState, onEvent: (TableAdminEvent) -> Unit) {
    Scaffold(
        topBar = {
            BackTopBar(
                onBack = { onEvent(TableAdminEvent.OnBackButtonClick) },
                title = stringResource(R.string.tables_admin),
                backContentDescription = stringResource(R.string.main_action_back),
            )
        },
        modifier = Modifier.fillMaxSize().safeDrawingPadding(),
    ) { padding ->
        Column(Modifier.padding(padding)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = WanderingTableSpacing.m),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Button(enabled = !state.busy, onClick = { onEvent(TableAdminEvent.OnAddTableClick) }) {
                    Text(stringResource(R.string.tables_add))
                }
                TextButton(enabled = !state.busy, onClick = { onEvent(TableAdminEvent.OnRefreshClick) }) {
                    Text(stringResource(R.string.tables_refresh))
                }
            }
            ScheduleDate(state, onEvent)
            if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (state.dialog == null && state.error != null) {
                Text(
                    state.error.getText(),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(WanderingTableSpacing.m),
                )
            }
            LazyColumn(
                contentPadding = PaddingValues(WanderingTableSpacing.m),
                verticalArrangement = Arrangement.spacedBy(WanderingTableSpacing.m),
            ) {
                if (state.tables.isEmpty() && !state.busy && state.error == null) {
                    item { Text(stringResource(R.string.tables_empty)) }
                }
                items(state.tables, key = { it.id }) { table ->
                    TableCard(table, !state.busy, state.date, onEvent)
                }
            }
        }
    }
    state.dialog?.let { dialog -> TableAdminDialog(dialog, state, onEvent) }
}

@Composable
private fun ScheduleDate(state: TableAdminState, onEvent: (TableAdminEvent) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        TextButton(
            enabled = !state.busy,
            onClick = { onEvent(TableAdminEvent.OnDateChanged(state.date.minusDays(1))) },
        ) { Text(stringResource(R.string.booking_previous)) }
        TextButton(enabled = !state.busy, onClick = { picking = true }) {
            Text(state.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)))
        }
        TextButton(
            enabled = !state.busy,
            onClick = { onEvent(TableAdminEvent.OnDateChanged(state.date.plusDays(1))) },
        ) { Text(stringResource(R.string.booking_next)) }
    }
    if (picking) {
        StartDatePicker(
            state.date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            onPicked = {
                picking = false
                onEvent(TableAdminEvent.OnDateChanged(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()))
            },
            onDismiss = { picking = false },
        )
    }
}

@Composable
private fun TableCard(
    table: ClubTable,
    enabled: Boolean,
    date: LocalDate,
    onEvent: (TableAdminEvent) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(WanderingTableSpacing.m),
            verticalArrangement = Arrangement.spacedBy(WanderingTableSpacing.s),
        ) {
            Text(table.name, style = MaterialTheme.typography.titleLarge)
            if (table.description.isNotBlank()) Text(table.description)
            if (table.reservations.isEmpty()) Text(stringResource(R.string.booking_empty))
            table.reservations.forEach { booking ->
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = booking.timeRangeLabel(date),
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Text(
                            if (booking.maintenance) stringResource(R.string.tables_maintenance)
                            else booking.eventTitle ?: booking.eventId,
                        )
                    }
                    if (booking.endsAt?.isAfter(Instant.now()) != false) {
                        TextButton(
                            enabled = enabled,
                            onClick = { onEvent(TableAdminEvent.OnReleaseTableClick(table.id, booking.id)) },
                        ) { Text(stringResource(R.string.tables_release)) }
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(WanderingTableSpacing.s)) {
                if (!date.isBefore(LocalDate.now())) {
                    TextButton(enabled = enabled, onClick = { onEvent(TableAdminEvent.OnMaintainTableClick(table.id)) }) {
                        Text(stringResource(R.string.tables_maintain))
                    }
                }
                if (table.canDelete) {
                    TextButton(enabled = enabled, onClick = { onEvent(TableAdminEvent.OnDeleteTableClick(table.id)) }) {
                        Text(stringResource(R.string.tables_delete), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun MaintenanceForm(
    dialog: TableDialog.Maintenance,
    enabled: Boolean,
    onEvent: (TableAdminEvent) -> Unit,
) {
    Text(dialog.table.name, style = MaterialTheme.typography.titleMedium)
    fun change(start: Instant = dialog.start, end: Instant = dialog.end, indefinite: Boolean = dialog.indefinite) {
        onEvent(TableAdminEvent.OnMaintenanceIntervalChanged(start, end, indefinite))
    }
    DateAndTime(stringResource(R.string.booking_start), dialog.start, enabled) {
        change(start = it, end = if (dialog.end <= it) it.plusSeconds(3600) else dialog.end)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(dialog.indefinite, { change(indefinite = it) }, enabled = enabled)
        Text(stringResource(R.string.booking_indefinite))
    }
    if (!dialog.indefinite) {
        DateAndTime(stringResource(R.string.booking_until), dialog.end, enabled) { change(end = it) }
        if (!dialog.valid) Text(stringResource(R.string.booking_invalid_end), color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun DateAndTime(label: String, value: Instant, enabled: Boolean, onChange: (Instant) -> Unit) {
    var dateOpen by rememberSaveable { mutableStateOf(false) }
    var timeOpen by rememberSaveable { mutableStateOf(false) }
    val local = value.atZone(ZoneId.systemDefault())
    Text(label, style = MaterialTheme.typography.labelLarge)
    FlowRow {
        TextButton(onClick = { dateOpen = true }, enabled = enabled) {
            Text(local.toLocalDate().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)))
        }
        TextButton(onClick = { timeOpen = true }, enabled = enabled) { Text(value.toTimeFieldLabel()) }
    }
    if (dateOpen) {
        StartDatePicker(
            local.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            onPicked = {
                dateOpen = false
                val date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                onChange(date.atTime(local.toLocalTime()).atZone(local.zone).toInstant())
            },
            onDismiss = { dateOpen = false },
        )
    }
    if (timeOpen) {
        StartTimePicker(
            local.toLocalTime(),
            onPicked = { hour, minute ->
                timeOpen = false
                onChange(local.withHour(hour).withMinute(minute).toInstant())
            },
            onDismiss = { timeOpen = false },
        )
    }
}

@Composable
private fun TableAdminDialog(
    dialog: TableDialog,
    state: TableAdminState,
    onEvent: (TableAdminEvent) -> Unit,
) {
    val action = when (dialog) {
        is TableDialog.Add -> R.string.tables_add
        is TableDialog.Delete -> R.string.tables_delete
        is TableDialog.Release -> R.string.tables_release
        is TableDialog.Maintenance -> R.string.tables_maintain
    }
    val dismiss = { onEvent(TableAdminEvent.OnDialogDismiss) }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(stringResource(action)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(WanderingTableSpacing.s),
            ) {
                when (dialog) {
                    is TableDialog.Add -> {
                        OutlinedTextField(
                            value = dialog.name,
                            enabled = !state.busy,
                            onValueChange = { onEvent(TableAdminEvent.OnTableNameChanged(it)) },
                            singleLine = true,
                            label = { Text(stringResource(R.string.tables_name)) },
                        )
                        OutlinedTextField(
                            value = dialog.description,
                            enabled = !state.busy,
                            onValueChange = { onEvent(TableAdminEvent.OnTableDescriptionChanged(it)) },
                            minLines = 2,
                            maxLines = 5,
                            label = { Text(stringResource(R.string.tables_description)) },
                        )
                    }
                    is TableDialog.Maintenance -> MaintenanceForm(dialog, !state.busy, onEvent)
                    is TableDialog.Delete -> Text(stringResource(R.string.tables_delete_warning, dialog.table.name))
                    is TableDialog.Release -> Text(
                        stringResource(
                            R.string.tables_release_warning,
                            dialog.table.name,
                            dialog.booking.eventTitle ?: dialog.booking.eventId,
                            dialog.booking.timeRangeLabel(state.date),
                        ),
                    )
                }
                state.error?.let { Text(it.getText(), color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(
                enabled = !state.busy && when (dialog) {
                    is TableDialog.Add -> dialog.name.isNotBlank()
                    is TableDialog.Maintenance -> dialog.valid
                    else -> true
                },
                onClick = { onEvent(TableAdminEvent.OnDialogConfirmClick) },
            ) { Text(stringResource(action)) }
        },
        dismissButton = {
            TextButton(enabled = !state.busy, onClick = dismiss) {
                Text(stringResource(R.string.main_action_cancel))
            }
        },
    )
}
