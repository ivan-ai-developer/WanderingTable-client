package ru.gohasoft.wanderingtable.data.user.local

import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ru.gohasoft.wanderingtable.data.user.local.db.UserDatabase
import ru.gohasoft.wanderingtable.domain.user.model.FavoriteGame
import ru.gohasoft.wanderingtable.domain.user.model.Role
import ru.gohasoft.wanderingtable.domain.user.model.User
import ru.gohasoft.wanderingtable.domain.user.model.UserProfile
import ru.gohasoft.wanderingtable.domain.user.model.UserStats

class UserDatabaseTest {
    @Test
    fun replacingChildrenIsAtomicAndPreservesOrder() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, UserDatabase::class.java).build()
        try {
            val local = LocalDataSource(db.profileDao())
            val games = listOf(FavoriteGame("z", "Chess", 3), FavoriteGame("a", "Go", 2))
            val user = User("me", "Alice", "a@example.com", roles = listOf(Role.PLAYER))
            val initial = UserProfile(user, UserStats("me", 5, 2, 1, 2, games))
            local.saveProfile(initial)
            val next = UserProfile(user.copy(roles = emptyList()), initial.stats.copy(favoriteGames = games.takeLast(1)))
            try {
                db.withTransaction {
                    local.saveProfile(next)
                    throw CancellationException()
                }
            } catch (_: CancellationException) {
                assertEquals(initial, local.getProfile().first())
            }
            local.saveProfile(next)
            assertEquals(next, local.getProfile().first())
            local.clear()
            assertNull(local.getProfile().first())
        } finally {
            db.close()
        }
    }
}
