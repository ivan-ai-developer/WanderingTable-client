package ru.gohasoft.wanderingtable.data.game.mapper.history

import java.time.Instant
import ru.gohasoft.wanderingtable.data.game.local.history.dbo.HistoryReservationDbo
import ru.gohasoft.wanderingtable.data.game.local.history.dbo.HistoryTableDbo
import ru.gohasoft.wanderingtable.data.game.local.history.dbo.HistoryTableSnapshot
import ru.gohasoft.wanderingtable.domain.game.model.table.ClubTable
import ru.gohasoft.wanderingtable.domain.game.model.table.TableReservation

internal fun ClubTable.toHistoryTable(position: Int) = HistoryTableSnapshot(
    row = HistoryTableDbo(0, position, id, name, description, canDelete),
    reservations = reservations.mapIndexed { index, booking ->
        HistoryReservationDbo(
            0, index, booking.id, booking.eventId, booking.eventTitle, booking.maintenance,
            booking.startsAt.toString(), booking.endsAt?.toString(),
        )
    },
)

internal fun HistoryTableSnapshot.toTable() = ClubTable(
    id = row.id,
    name = row.name,
    description = row.description,
    canDelete = row.canDelete,
    reservations = reservations.sortedBy { it.position }.map {
        TableReservation(
            it.id, row.id, it.eventId, it.eventTitle, it.maintenance,
            Instant.parse(it.startsAt), it.endsAt?.let(Instant::parse),
        )
    },
)
