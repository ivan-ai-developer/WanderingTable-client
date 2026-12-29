package ru.gohasoft.wanderingtable.data.game.mapper.table

import java.time.Instant
import ru.gohasoft.wanderingtable.data.game.local.table.dbo.ScheduleReservationDbo
import ru.gohasoft.wanderingtable.data.game.local.table.dbo.ScheduleTableDbo
import ru.gohasoft.wanderingtable.data.game.local.table.dbo.ScheduleTableSnapshot
import ru.gohasoft.wanderingtable.domain.game.model.table.ClubTable
import ru.gohasoft.wanderingtable.domain.game.model.table.TableReservation

internal fun ClubTable.toScheduleTable(position: Int) = ScheduleTableSnapshot(
    row = ScheduleTableDbo(0, position, id, name, description, canDelete),
    reservations = reservations.mapIndexed { index, booking ->
        ScheduleReservationDbo(
            0, index, booking.id, booking.eventId, booking.eventTitle, booking.maintenance,
            booking.startsAt.toString(), booking.endsAt?.toString(),
        )
    },
)

internal fun ScheduleTableSnapshot.toTable() = ClubTable(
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
