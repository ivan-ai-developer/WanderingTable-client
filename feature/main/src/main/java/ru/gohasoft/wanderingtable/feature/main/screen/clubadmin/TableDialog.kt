package ru.gohasoft.wanderingtable.feature.main.screen.clubadmin

import java.time.Instant
import ru.gohasoft.wanderingtable.domain.game.model.table.ClubTable
import ru.gohasoft.wanderingtable.domain.game.model.table.TableReservation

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
