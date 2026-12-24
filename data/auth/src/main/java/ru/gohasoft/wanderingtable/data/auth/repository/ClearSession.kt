package ru.gohasoft.wanderingtable.data.auth.repository

import ru.gohasoft.wanderingtable.core.data.cache.CacheCleaner
import ru.gohasoft.wanderingtable.data.auth.local.LocalDataSource

/** Explicit sign-out and rejected refresh tokens must invalidate the same account data. */
internal suspend fun LocalDataSource.clearSession(cleaners: Set<CacheCleaner>) {
    clear()
    // A failing feature cache must not prevent the remaining stores from being cleared.
    cleaners.forEach { cleaner -> runCatching { cleaner.clear() } }
}
