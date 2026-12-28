package ru.gohasoft.wanderingtable.core.presentation.navigation.command

import ru.gohasoft.wanderingtable.core.presentation.navigation.command.context.nav3.Navigation3CommandContext
import ru.gohasoft.wanderingtable.core.presentation.navigation.screen.Screen

/** Pop to the last matching entry. On a miss, run [backupCommand] on the unchanged stack, if supplied. */
class BackTo(
    private val screenClass: Class<out Screen>,
    private val backupCommand: Command? = null,
    private val predicate: (Screen) -> Boolean = { true },
) : Command {
    fun matches(screen: Screen): Boolean = screenClass.isInstance(screen) && predicate(screen)

    override suspend fun execute(context: Navigation3CommandContext) {
        val stack = context.backStack
        val index = stack.indexOfLast { it is Screen && matches(it) }
        if (index < 0) {
            backupCommand?.execute(context)
            return
        }
        while (stack.size > index + 1) stack.removeLastOrNull()
    }
}

inline fun <reified S : Screen> BackTo(
    backupCommand: Command? = null,
    crossinline predicate: (S) -> Boolean = { true },
): BackTo = BackTo(S::class.java, backupCommand) { predicate(it as S) }
