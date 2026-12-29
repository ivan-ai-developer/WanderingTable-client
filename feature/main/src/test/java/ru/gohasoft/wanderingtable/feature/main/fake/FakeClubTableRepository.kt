package ru.gohasoft.wanderingtable.feature.main.fake

import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.domain.game.model.table.ClubTable
import ru.gohasoft.wanderingtable.domain.game.repository.table.ClubTableRepository

internal class FakeClubTableRepository : ClubTableRepository {
    var tables = listOf(ClubTable("a", "A", "Window"), ClubTable("b", "B", "Door"))
    private val schedules = MutableStateFlow(tables)

    fun refresh() {
        schedules.value = tables
    }

    var releaseResult: Result<ClubTable> = Result.Success(null)
    val releases = mutableListOf<Triple<String, String, Boolean>>()
    val deleted = mutableListOf<String>()
    val maintained = mutableListOf<String>()
    val created = mutableListOf<Pair<String, String>>()
    var interval: Pair<Instant, Instant>? = null
    var maintenance: Pair<Instant, Instant?>? = null
    var releasedId: String? = null
    var freeOnlyRequested = false

    override fun getTables(freeOnly: Boolean, start: Instant, end: Instant, forceRefresh: Boolean) = schedules.map { rows ->
        Result.Success(rows.filter { !freeOnly || it.reservations.isEmpty() })
    }.also {
        if (forceRefresh) refresh()
        freeOnlyRequested = freeOnly
        interval = start to end
    }

    override fun create(name: String, description: String) = flowOf(
        Result.Success(ClubTable("new", name, description))
    ).also { created += name to description }

    override fun maintain(id: String, start: Instant, end: Instant?) = flowOf(Result.Success(tables.first { it.id == id }))
        .also { maintained += id; maintenance = start to end }

    override fun release(id: String, reservationId: String, expectedEventId: String, confirmed: Boolean) =
        flowOf(releaseResult).also { releasedId = reservationId; releases += Triple(id, expectedEventId, confirmed) }

    override fun delete(id: String) = flowOf(Result.Success(Unit)).also { deleted += id }
}
