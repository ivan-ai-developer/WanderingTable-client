package ru.gohasoft.wanderingtable.feature.main.screen.shell

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import kotlinx.serialization.Serializable
import ru.gohasoft.wanderingtable.core.presentation.navigation.screen.compose.ComposableScreen
import ru.gohasoft.wanderingtable.core.presentation.viewmodel.MviContent
import ru.gohasoft.wanderingtable.core.uikit.components.navigation.BottomNavBar
import ru.gohasoft.wanderingtable.core.uikit.components.navigation.BottomNavItem
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableSpacing
import ru.gohasoft.wanderingtable.feature.main.R
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.games.GamesContent
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.home.HomeContent
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.profile.ProfileContent

/**
 * The one entry the back stack holds while the user is inside the app. Tabs live inside it as
 * composables, so switching tabs is state rather than navigation. System back returns to Home
 * from the other tabs and leaves the app only from Home.
 */
@Serializable
internal data object MainShellScreen : ComposableScreen() {

    @Composable
    override fun Content() {
        MviContent(hiltViewModel<MainShellViewModel>()) { state ->
            MainShellContent(state, ::onEvent)
        }
    }
}

@Composable
private fun MainShellContent(
    state: MainShellState,
    onEvent: (MainShellEvent) -> Unit,
) {
    BackHandler(enabled = state.tab != MainTab.HOME && !state.isCreateSheetVisible) {
        onEvent(MainShellEvent.OnNavItemSelected(MainTab.HOME.navIndex))
    }

    MainShellScaffold(
        tab = state.tab,
        onItemSelected = { index -> onEvent(MainShellEvent.OnNavItemSelected(index)) },
    ) { contentPadding ->
        when (state.tab) {
            MainTab.HOME -> HomeContent(
                hasUnreadNotifications = state.hasUnreadNotifications,
                onBellClick = { onEvent(MainShellEvent.OnBellClick) },
                contentPadding = contentPadding,
            )

            MainTab.GAMES -> GamesContent(
                contentPadding = contentPadding,
            )

            MainTab.PROFILE -> ProfileContent(
                contentPadding = contentPadding,
            )
        }
    }

    if (state.isCreateSheetVisible) {
        CreateChoiceSheet(
            canPostNews = state.canPostNews,
            canCreateGames = state.canCreateGames,
            onPostClubNewsClick = { onEvent(MainShellEvent.OnPostClubNewsClick) },
            onCreateGameClick = { onEvent(MainShellEvent.OnCreateGameClick) },
            onFindOpponentClick = { onEvent(MainShellEvent.OnFindOpponentClick) },
            onDismiss = { onEvent(MainShellEvent.OnCreateSheetDismissed) },
        )
    }
}

@Composable
internal fun MainShellScaffold(
    tab: MainTab,
    onItemSelected: (Int) -> Unit,
    navigationBars: WindowInsets = WindowInsets.navigationBars,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        // Tabs handle the status bar. Only the bottom bar consumes the navigation insets.
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            BottomNavBar(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(navigationBars)
                    // Scaffold includes this top 8 dp gap in the measured bottom padding.
                    .padding(WanderingTableSpacing.s)
                    .testTag("main_bottom_bar"),
                items = mainNavItems(),
                selectedIndex = tab.navIndex,
                onItemSelected = onItemSelected,
            )
        },
        content = content,
    )
}

/**
 * The kit ships an English-only default list; the labels are built here so they follow the app's
 * locale. Order must match [MainTab.navIndex] and [MainTab.CREATE_NAV_INDEX].
 */
@Composable
private fun mainNavItems(): List<BottomNavItem> = listOf(
    BottomNavItem(label = stringResource(R.string.nav_home), icon = Icons.Default.Home),
    BottomNavItem(label = stringResource(R.string.nav_games), icon = Icons.AutoMirrored.Filled.List),
    BottomNavItem(
        label = stringResource(R.string.nav_create),
        icon = Icons.Default.Add,
        isCreate = true,
    ),
    BottomNavItem(label = stringResource(R.string.nav_profile), icon = Icons.Default.Person),
)

// No preview here on purpose: the shell's children resolve their own ViewModels through Hilt, so
// it cannot render outside a Hilt-managed activity. Each tab previews its own stateless content.
