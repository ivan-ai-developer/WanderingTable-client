package ru.gohasoft.wanderingtable.feature.main.about

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import org.junit.jupiter.api.Test
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Back
import ru.gohasoft.wanderingtable.feature.main.fake.FakeRouter
import ru.gohasoft.wanderingtable.feature.main.screen.about.AboutAppEvent
import ru.gohasoft.wanderingtable.feature.main.screen.about.AboutAppViewModel

class AboutAppViewModelTest {
    @Test
    fun `shows the supplied build version and returns to the previous screen`() {
        val router = FakeRouter()
        val vm = AboutAppViewModel(router, versionName = "1.2.3-beta")
        assertThat(vm.state.value.versionName).isEqualTo("1.2.3-beta")
        vm.onEvent(AboutAppEvent.OnBackClick)
        assertThat(router.executedCommands.single()).isInstanceOf(Back::class)
    }
}
