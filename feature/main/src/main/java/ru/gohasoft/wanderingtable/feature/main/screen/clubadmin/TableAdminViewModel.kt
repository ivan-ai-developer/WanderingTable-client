package ru.gohasoft.wanderingtable.feature.main.screen.clubadmin

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.exception.NetworkException
import ru.gohasoft.wanderingtable.core.domain.firstSuccessOrErrorResult
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Back
import ru.gohasoft.wanderingtable.core.presentation.navigation.router.Router
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource.StringResource
import ru.gohasoft.wanderingtable.core.presentation.viewmodel.MviViewModel
import ru.gohasoft.wanderingtable.domain.game.model.table.TableReservation
import ru.gohasoft.wanderingtable.domain.game.repository.table.ClubTableRepository
import ru.gohasoft.wanderingtable.feature.main.R
import ru.gohasoft.wanderingtable.feature.main.mapper.toLoadError

@HiltViewModel
internal class TableAdminViewModel @Inject constructor(
    private val router: Router,
    private val repository: ClubTableRepository,
) : MviViewModel<TableAdminState, TableAdminEvent, Unit>() {
    private val _state = MutableStateFlow(TableAdminState())
    override val state = _state.asStateFlow()

    private var scheduleJob: Job? = null

    init {
        reload()
    }

    override fun onEvent(event: TableAdminEvent) {
        if (event == TableAdminEvent.OnBackButtonClick) {
            router.execute(Back())
            return
        }
        val current = state.value
        if (current.busy) return
        val dialog = current.dialog
        if (dialog != null) {
            when {
                event == TableAdminEvent.OnDialogDismiss -> show(null)
                event == TableAdminEvent.OnDialogConfirmClick -> confirm(dialog)
                dialog is TableDialog.Maintenance && event is TableAdminEvent.OnMaintenanceIntervalChanged ->
                    show(dialog.copy(start = event.start, end = event.end, indefinite = event.indefinite))
                dialog is TableDialog.Add && event is TableAdminEvent.OnTableNameChanged ->
                    show(dialog.copy(name = event.value.take(100)))
                dialog is TableDialog.Add && event is TableAdminEvent.OnTableDescriptionChanged ->
                    show(dialog.copy(description = event.value.take(1000)))
            }
            return
        }
        fun table(id: String) = current.tables.firstOrNull { it.id == id }
        when (event) {
            TableAdminEvent.OnRefreshClick -> reload()
            is TableAdminEvent.OnDateChanged -> {
                _state.update { it.copy(date = event.date, tables = emptyList()) }
                reload()
            }
            TableAdminEvent.OnAddTableClick -> show(TableDialog.Add())
            is TableAdminEvent.OnDeleteTableClick -> table(event.id)?.let {
                if (it.canDelete) show(TableDialog.Delete(it))
            }
            is TableAdminEvent.OnMaintainTableClick -> table(event.id)?.let {
                val start = if (current.date <= LocalDate.now()) {
                    Instant.now().truncatedTo(ChronoUnit.MINUTES)
                } else {
                    current.date.atTime(LocalTime.NOON).atZone(ZoneId.systemDefault()).toInstant()
                }
                show(TableDialog.Maintenance(it, start, start.plusSeconds(3600)))
            }
            is TableAdminEvent.OnReleaseTableClick -> table(event.id)?.let {
                val booking = it.reservations.find { item -> item.id == event.reservationId } ?: return
                if (booking.maintenance) release(booking, confirmed = false)
                else show(TableDialog.Release(it, booking))
            }
            else -> Unit
        }
    }

    private fun show(dialog: TableDialog?) {
        _state.update { it.copy(dialog = dialog, error = null) }
    }

    private fun confirm(dialog: TableDialog) {
        when (dialog) {
            is TableDialog.Add -> if (dialog.name.isNotBlank()) {
                reload(repository.create(dialog.name.trim(), dialog.description.trim()))
            }
            is TableDialog.Delete -> reload(repository.delete(dialog.table.id))
            is TableDialog.Release -> release(dialog.booking, confirmed = true)
            is TableDialog.Maintenance -> {
                val start = maxOf(Instant.now(), dialog.start)
                if (!dialog.valid || (!dialog.indefinite && dialog.end <= start)) {
                    _state.update { it.copy(error = StringResource(R.string.booking_invalid_end)) }
                    return
                }
                reload(repository.maintain(dialog.table.id, start, dialog.end.takeUnless { dialog.indefinite }))
            }
        }
    }

    private fun release(booking: TableReservation, confirmed: Boolean) {
        reload(repository.release(booking.tableId, booking.id, booking.eventId, confirmed))
    }

    private fun reload(change: Flow<Result<Any>>? = null) {
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            val maintenance = state.value.dialog as? TableDialog.Maintenance
            val result = change?.firstSuccessOrErrorResult()
            val error = (result as? Result.Error)?.error
            val stale = error is NetworkException.Conflict || error is NetworkException.NotFound
            if (error != null && !stale) {
                _state.update { it.copy(busy = false, error = error.toLoadError()) }
                return@launch
            }
            val zone = ZoneId.systemDefault()
            val day = if (maintenance != null && !stale) {
                maxOf(LocalDate.now(), maintenance.start.atZone(zone).toLocalDate())
            } else state.value.date
            scheduleJob?.cancel()
            _state.update { it.copy(dialog = null, date = day, busy = true, tables = if (it.date == day) it.tables else emptyList()) }
            scheduleJob = viewModelScope.launch {
                observeDay(day, zone, stale, maintenance != null)
            }
        }
    }

    private suspend fun observeDay(day: LocalDate, zone: ZoneId, stale: Boolean, maintenance: Boolean) {
        var initial = true
        repository.getTables(
            freeOnly = false,
            start = day.atStartOfDay(zone).toInstant(),
            end = day.plusDays(1).atStartOfDay(zone).toInstant(),
            forceRefresh = true,
        ).collect { list ->
            _state.update {
                it.copy(
                    tables = list.data ?: it.tables,
                    busy = if (initial) list is Result.Loading else it.busy,
                    error = when {
                        !initial -> it.error
                        list is Result.Error -> list.error.toLoadError()
                        stale && maintenance -> StringResource(R.string.booking_overlap)
                        stale -> StringResource(R.string.tables_stale)
                        else -> null
                    },
                )
            }
            if (list !is Result.Loading) initial = false
        }
    }
}
