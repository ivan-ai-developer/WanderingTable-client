package ru.gohasoft.wanderingtable.feature.main.screen.gamedetail

import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource

internal data class PlayerUi(
    val name: TextResource,
    val initials: String,
    val level: TextResource?,
    val winRateLabel: TextResource?,
    val id: String,
)
