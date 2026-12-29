package ru.gohasoft.wanderingtable.data.user.mapper

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import org.junit.jupiter.api.Test
import ru.gohasoft.wanderingtable.data.user.remote.dto.UserDto
import ru.gohasoft.wanderingtable.data.user.remote.dto.UserProfileDto

class UserMappersTest {

    @Test
    fun `the optional private avatar survives a cache round trip`() {
        val dto = UserProfileDto(UserDto("one", "Alice", "a@example.com"))
        assertThat(dto.toUserProfile().user.avatarUrl).isNull()
        val profile = dto.copy(avatarBase64 = "/9j/2Q==").toUserProfile()
        val cached = profile.toCachedProfileDbo().toUserProfile()
        assertThat(cached.user.avatarUrl).isEqualTo("data:image/jpeg;base64,/9j/2Q==")
    }

    @Test
    fun `unknown role names are dropped instead of failing the profile`() {
        val profile = UserProfileDto(
            user = UserDto(
                id = "u1",
                name = "Alex",
                email = "alex@example.com",
                roles = listOf("PLAYER", "TIME_LORD"),
            ),
        ).toUserProfile()

        assertThat(profile.user.roles.map { it.name }).containsExactly("PLAYER")
    }

    /** `stats` is optional on the wire; the profile screen still needs numbers to render. */
    @Test
    fun `a profile without stats reads as zeroes`() {
        val profile = UserProfileDto(
            user = UserDto(id = "u1", name = "Alex", email = "alex@example.com"),
        ).toUserProfile()

        assertThat(profile.stats.userId).isEqualTo("u1")
        assertThat(profile.stats.gamesPlayed).isEqualTo(0)
        assertThat(profile.stats.favoriteGames).containsExactly()
    }

}
