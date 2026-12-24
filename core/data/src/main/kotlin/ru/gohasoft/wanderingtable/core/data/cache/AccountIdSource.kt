package ru.gohasoft.wanderingtable.core.data.cache

import kotlinx.coroutines.flow.Flow

/** Observes the locally stored session without starting a profile refresh. */
fun interface AccountIdSource {
    fun accountIds(): Flow<String?>
}
