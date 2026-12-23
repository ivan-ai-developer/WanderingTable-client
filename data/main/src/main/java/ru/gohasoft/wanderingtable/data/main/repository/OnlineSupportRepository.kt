package ru.gohasoft.wanderingtable.data.main.repository

import javax.inject.Inject
import ru.gohasoft.wanderingtable.core.data.repository.ResultFlow
import ru.gohasoft.wanderingtable.core.domain.repository.SupportRepository
import ru.gohasoft.wanderingtable.data.main.remote.SupportRemoteDataSource

internal class OnlineSupportRepository @Inject constructor(
    private val remote: SupportRemoteDataSource,
) : SupportRepository {
    override fun getDocument(language: String, dark: Boolean) = ResultFlow.onlineOnly {
        remote.getDocument(language, dark)
    }
}
