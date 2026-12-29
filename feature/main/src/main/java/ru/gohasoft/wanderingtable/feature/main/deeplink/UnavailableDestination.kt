package ru.gohasoft.wanderingtable.feature.main.deeplink

import ru.gohasoft.wanderingtable.core.presentation.navigation.command.NewRoot
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.ShowSnackbar
import ru.gohasoft.wanderingtable.core.presentation.navigation.deeplink.DeepLinkResult
import ru.gohasoft.wanderingtable.core.presentation.utils.SnackbarScreenConfig
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource.StringResource
import ru.gohasoft.wanderingtable.feature.main.screen.shell.MainShellScreen

internal fun HomeTabRequests.unavailable(messageId: Int): DeepLinkResult {
    return DeepLinkResult.Execute(
        NewRoot(MainShellScreen),
        { selectHome() },
        ShowSnackbar(SnackbarScreenConfig { message(StringResource(messageId)) }),
        arrived = { it == MainShellScreen },
    )
}
