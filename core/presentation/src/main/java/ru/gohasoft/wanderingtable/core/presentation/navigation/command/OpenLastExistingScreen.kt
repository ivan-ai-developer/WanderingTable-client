package ru.gohasoft.wanderingtable.core.presentation.navigation.command

import ru.gohasoft.wanderingtable.core.presentation.navigation.command.context.nav3.Navigation3CommandContext
import ru.gohasoft.wanderingtable.core.presentation.navigation.screen.compose.ComposableScreen

/** Reuses an existing detail entry with the same arguments, or use backupCommand. */
class OpenLastExistingScreen(
    val screen: ComposableScreen,
    val backupCommand: Command = Forward(screen)
) : Command {
    override suspend fun execute(context: Navigation3CommandContext) {
        val stack = context.backStack
        val index = stack.indexOfLast { it == screen }
        if (index < 0) {
            backupCommand.execute(context)
        } else {
            while (stack.size > index + 1) stack.removeLastOrNull()
        }
    }
}
