package ru.gohasoft.wanderingtable.core.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.gohasoft.wanderingtable.core.domain.Result

interface SupportRepository {
    fun getDocument(language: String, dark: Boolean): Flow<Result<ByteArray>>
}
