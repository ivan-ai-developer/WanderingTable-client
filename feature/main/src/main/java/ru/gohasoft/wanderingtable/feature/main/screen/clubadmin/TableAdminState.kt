package ru.gohasoft.wanderingtable.feature.main.screen.clubadmin

import java.time.LocalDate
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource
import ru.gohasoft.wanderingtable.domain.game.model.table.ClubTable

internal data class TableAdminState(
    val date: LocalDate = LocalDate.now(),
    val tables: List<ClubTable> = emptyList(),
    val busy: Boolean = false,
    val error: TextResource? = null,
    val dialog: TableDialog? = null,
)
