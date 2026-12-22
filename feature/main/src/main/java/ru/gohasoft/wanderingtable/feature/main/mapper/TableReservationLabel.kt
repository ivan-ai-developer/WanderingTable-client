package ru.gohasoft.wanderingtable.feature.main.mapper

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import ru.gohasoft.wanderingtable.core.domain.model.event.TableReservation
import ru.gohasoft.wanderingtable.feature.main.R

@Composable
internal fun TableReservation.timeRangeLabel(day: LocalDate): String {
    fun label(value: Instant): String =
        if (value.atZone(ZoneId.systemDefault()).toLocalDate() == day) value.toTimeFieldLabel()
        else value.toDateTimeLabel()
    return endsAt?.let { stringResource(R.string.booking_range, label(startsAt), label(it)) }
        ?: stringResource(R.string.booking_open, label(startsAt))
}
