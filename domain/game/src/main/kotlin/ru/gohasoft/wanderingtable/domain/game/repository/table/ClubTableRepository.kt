package ru.gohasoft.wanderingtable.domain.game.repository.table

import java.time.Instant
import kotlinx.coroutines.flow.Flow
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.domain.game.model.table.ClubTable

interface ClubTableRepository {
    fun getTables(freeOnly: Boolean, start: Instant, end: Instant, forceRefresh: Boolean = true): Flow<Result<List<ClubTable>>>
    fun create(name: String, description: String): Flow<Result<ClubTable>>
    fun delete(id: String): Flow<Result<Unit>>
    fun maintain(id: String, start: Instant, end: Instant?): Flow<Result<ClubTable>>
    fun release(id: String, reservationId: String, expectedEventId: String, confirmed: Boolean): Flow<Result<ClubTable>>
}
