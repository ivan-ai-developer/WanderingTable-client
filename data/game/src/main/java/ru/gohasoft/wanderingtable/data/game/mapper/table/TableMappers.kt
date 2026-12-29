package ru.gohasoft.wanderingtable.data.game.mapper.table

import java.time.Instant
import ru.gohasoft.wanderingtable.data.game.remote.table.dto.ClubTableDto
import ru.gohasoft.wanderingtable.domain.game.model.table.ClubTable
import ru.gohasoft.wanderingtable.domain.game.model.table.TableReservation

internal fun ClubTableDto.toClubTable() = ClubTable(
    id, name, description,
    reservations = reservations.map {
        TableReservation(
            it.id, id, it.eventId, it.eventTitle, it.maintenance,
            Instant.parse(it.startsAt), it.endsAt?.let(Instant::parse),
        )
    },
    canDelete = canDelete,
)
