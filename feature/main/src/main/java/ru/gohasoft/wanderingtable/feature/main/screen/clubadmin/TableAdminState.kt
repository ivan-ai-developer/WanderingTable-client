package ru.gohasoft.wanderingtable.feature.main.screen.clubadmin

import ru.gohasoft.wanderingtable.core.domain.model.event.ClubTable
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource

import ru.gohasoft.wanderingtable.core.domain.model.event.TableReservation
import java.time.Instant
import java.time.LocalDate

internal data class TableAdminState(
    val date: LocalDate = LocalDate.now(),
    val tables: List<ClubTable> = emptyList(),
    val busy: Boolean = false,
    val error: TextResource? = null,
    val dialog: TableDialog? = null,
)

internal sealed interface TableDialog {
    data class Add(val name: String = "", val description: String = "") : TableDialog
    data class Delete(val table: ClubTable) : TableDialog
    data class Release(val table: ClubTable, val booking: TableReservation) : TableDialog
    data class Maintenance(
        val table: ClubTable,
        val start: Instant,
        val end: Instant,
        val indefinite: Boolean = false,
    ) : TableDialog {
        val valid: Boolean get() = indefinite || end > start
    }
}
