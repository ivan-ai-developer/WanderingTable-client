package ru.gohasoft.wanderingtable.data.user.local

import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.gohasoft.wanderingtable.core.data.cache.CacheCleaner
import ru.gohasoft.wanderingtable.data.user.local.db.dao.ProfileDao
import ru.gohasoft.wanderingtable.data.user.mapper.toCachedProfileDbo
import ru.gohasoft.wanderingtable.data.user.mapper.toUserProfile
import ru.gohasoft.wanderingtable.domain.user.model.UserProfile

internal class LocalDataSource @Inject constructor(
    private val profileDao: ProfileDao,
) : CacheCleaner {
    fun getProfile(): Flow<UserProfile?> = profileDao.observeProfile().map { it?.toUserProfile() }

    suspend fun saveProfile(profile: UserProfile) = profileDao.save(profile.toCachedProfileDbo())

    override suspend fun clear() = profileDao.deleteAll()
}
