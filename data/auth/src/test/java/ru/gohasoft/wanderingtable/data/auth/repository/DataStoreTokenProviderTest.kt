package ru.gohasoft.wanderingtable.data.auth.repository

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import ru.gohasoft.wanderingtable.core.network.auth.TokenPair
import ru.gohasoft.wanderingtable.data.auth.fake.FakeCacheCleaner
import ru.gohasoft.wanderingtable.data.auth.fake.FakePreferencesDataStore
import ru.gohasoft.wanderingtable.data.auth.fake.FakeTokenCipher
import ru.gohasoft.wanderingtable.data.auth.local.LocalDataSource
import ru.gohasoft.wanderingtable.data.auth.local.dbo.CachedUserDbo

class DataStoreTokenProviderTest {

    private val store = FakePreferencesDataStore()
    private val localDataSource = LocalDataSource(
        dataStore = store,
        cipher = FakeTokenCipher(),
    )
    private val cache = FakeCacheCleaner()
    private val provider = DataStoreTokenProvider(localDataSource) { setOf(cache) }

    @Test
    fun `updated tokens are readable back`() = runTest {
        provider.updateTokens(TokenPair("access-2", "refresh-2"))

        assertThat(provider.accessToken()).isEqualTo("access-2")
        assertThat(provider.refreshToken()).isEqualTo("refresh-2")
    }

    @Test
    fun `clearing the session drops the cached user too`() = runTest {
        provider.updateTokens(TokenPair("access-1", "refresh-1"))
        localDataSource.saveUser(CachedUserDbo("user-1", "Alice", "alice@example.com"))

        provider.clearSession()

        assertThat(cache.clearCallCount).isEqualTo(1)
        assertThat(provider.accessToken()).isNull()
        // TokenBackedAuthRepository.getSession treats a cached user as proof of a session, so
        // leaving one behind would strand the app on credentials it can no longer refresh.
        assertThat(localDataSource.getUser().first()).isNull()
    }

    @Test
    fun rolesAreReplacedAndIncompleteUserIsIgnored() = runTest {
        val user = CachedUserDbo("1", "Alice", "alice@example.com", listOf("CLUB_MANAGER"))
        localDataSource.saveUser(user)
        assertThat(localDataSource.getUser().first()).isEqualTo(user)
        val next = user.copy(id = "2", roles = emptyList())
        localDataSource.saveUser(next)
        assertThat(localDataSource.getUser().first()).isEqualTo(next)
        store.edit { it.remove(stringPreferencesKey("email")) }
        assertThat(localDataSource.getUser().first()).isNull()
    }
}
