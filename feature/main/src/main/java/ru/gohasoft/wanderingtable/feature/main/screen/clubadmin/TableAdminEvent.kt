package ru.gohasoft.wanderingtable.feature.main.screen.clubadmin

import java.time.Instant
import java.time.LocalDate

internal sealed interface TableAdminEvent {
    data class OnDateChanged(val date: LocalDate) : TableAdminEvent
    data class OnMaintenanceIntervalChanged(val start: Instant, val end: Instant, val indefinite: Boolean) : TableAdminEvent
    data object OnBackButtonClick : TableAdminEvent
    data object OnRefreshClick : TableAdminEvent
    data object OnAddTableClick : TableAdminEvent
    data class OnTableNameChanged(val value: String) : TableAdminEvent
    data class OnTableDescriptionChanged(val value: String) : TableAdminEvent
    data class OnMaintainTableClick(val id: String) : TableAdminEvent
    data class OnReleaseTableClick(val id: String, val reservationId: String) : TableAdminEvent
    data class OnDeleteTableClick(val id: String) : TableAdminEvent
    data object OnDialogConfirmClick : TableAdminEvent
    data object OnDialogDismiss : TableAdminEvent
}
