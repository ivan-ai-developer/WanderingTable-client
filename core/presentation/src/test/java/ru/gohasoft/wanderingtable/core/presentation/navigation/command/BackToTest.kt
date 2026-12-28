package ru.gohasoft.wanderingtable.core.presentation.navigation.command

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import assertk.assertThat
import assertk.assertions.isEqualTo
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.context.nav3.Navigation3CommandContext
import ru.gohasoft.wanderingtable.core.presentation.navigation.screen.Screen

class BackToTest {
    private data object Home : Screen, NavKey
    private data class Detail(val id: Int, val forceRefresh: Boolean = false) : Screen, NavKey

    private fun context(vararg entries: NavKey) =
        Navigation3CommandContext(NavBackStack<NavKey>(*entries)) { error("Unexpected snackbar") }

    @Test
    fun `class alone pops to the last screen of that type`() = runTest {
        val context = context(Home, Detail(1), Detail(2), Home)
        BackTo<Detail>().execute(context)
        assertThat(context.backStack.toList()).isEqualTo(listOf(Home, Detail(1), Detail(2)))
    }

    @Test
    fun `missing class without backup leaves the stack intact`() = runTest {
        val context = context(Home)
        BackTo<Detail>().execute(context)
        assertThat(context.backStack.toList()).isEqualTo(listOf(Home))
    }

    @Test
    fun `predicate picks the last matching id and keeps its original arguments`() = runTest {
        val existing = Detail(1, forceRefresh = true)
        val context = context(Home, Detail(1), existing, Detail(2), Home)
        val command = BackTo<Detail>(backupCommand = Command { error("Unexpected backup") }) { it.id == 1 }
        command.execute(context)
        command.execute(context)
        assertThat(context.backStack.toList()).isEqualTo(listOf(Home, Detail(1), existing))
    }

    @Test
    fun `backup runs once on the unchanged stack when no id matches`() = runTest {
        val context = context(Home, Detail(2))
        val backup = Command { it.backStack.add(Detail(1)) }
        BackTo<Detail>(backupCommand = backup) { it.id == 1 }.execute(context)
        assertThat(context.backStack.toList()).isEqualTo(listOf(Home, Detail(2), Detail(1)))
    }
}
