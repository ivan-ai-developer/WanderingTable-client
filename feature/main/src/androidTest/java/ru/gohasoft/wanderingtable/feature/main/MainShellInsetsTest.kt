package ru.gohasoft.wanderingtable.feature.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource.DynamicString
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableTheme
import ru.gohasoft.wanderingtable.feature.main.model.GameEventUi
import ru.gohasoft.wanderingtable.feature.main.model.NewsItemUi
import ru.gohasoft.wanderingtable.feature.main.model.ProfileUi
import ru.gohasoft.wanderingtable.feature.main.screen.shell.MainShellScaffold
import ru.gohasoft.wanderingtable.feature.main.screen.shell.MainTab
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.games.GamesScreenContent
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.games.GamesState
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.home.HomeScreenContent
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.home.HomeState
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.profile.ProfileScreenContent
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.profile.ProfileState

class MainShellInsetsTest {
    @get:Rule val compose = createComposeRule()

    private val news = List(8) {
        NewsItemUi("post-$it", "Post $it", "Summary", "Body", "23.12.2026", DynamicString("Club"))
    }
    private val games = List(8) {
        GameEventUi(
            "game-$it", "Game $it", DynamicString("Host"), DynamicString("Today"), DynamicString("Any"),
            isMine = false, isJoined = false, canJoin = false,
        )
    }
    private val profile = ProfileUi(
        "me", "AN", "Alex Novak", DynamicString("Club"), "42", "19", DynamicString("Strategist"),
        canPostNews = true, isClubManager = true,
    )

    @Test
    fun lastRowClearsTheFloatingBarWhenSystemInsetsAndTextSizeChange() {
        val tab = mutableStateOf(MainTab.HOME)
        val inset = mutableStateOf(0.dp)
        val fontScale = mutableStateOf(1f)
        compose.setContent {
            val density = Density(LocalDensity.current.density, fontScale.value)
            CompositionLocalProvider(LocalDensity provides density) {
                WanderingTableTheme {
                    // Keep even the profile scrollable on tall phones.
                    Box(Modifier.height(480.dp).testTag("viewport")) {
                        MainShellScaffold(tab.value, {}, WindowInsets(bottom = inset.value)) { padding ->
                            when (tab.value) {
                                MainTab.HOME -> HomeScreenContent(
                                    HomeState(isLoading = false, news = news, showAllNews = true),
                                    {}, false, {}, padding,
                                )
                                MainTab.GAMES -> GamesScreenContent(
                                    GamesState(isLoading = false, games = games), {}, padding,
                                )
                                MainTab.PROFILE -> ProfileScreenContent(
                                    ProfileState(isLoading = false, profile = profile), {}, padding,
                                )
                            }
                        }
                    }
                }
            }
        }

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val gap = with(compose.density) { 8.dp.roundToPx().toFloat() }
        for (current in MainTab.entries) {
            val lastLabel = when (current) {
                MainTab.HOME -> news.last().title
                MainTab.GAMES -> games.last().title
                MainTab.PROFILE -> context.getString(R.string.profile_menu_log_out)
            }
            compose.runOnIdle { tab.value = current }
            for ((bottom, scale) in listOf(0.dp to 1f, 48.dp to 1f, 24.dp to 1.5f)) {
                compose.runOnIdle {
                    inset.value = bottom
                    fontScale.value = scale
                }
                compose.onNode(hasScrollToIndexAction()).performSemanticsAction(SemanticsActions.ScrollBy) {
                    it(0f, 10_000f)
                }
                val viewport = compose.onNodeWithTag("viewport").fetchSemanticsNode().boundsInRoot
                val bar = compose.onNodeWithTag("main_bottom_bar").fetchSemanticsNode().boundsInRoot
                val last = compose.onNodeWithText(lastLabel).fetchSemanticsNode().boundsInRoot
                val scenario = "$current, inset=$bottom, fontScale=$scale"
                val systemHeight = with(compose.density) { bottom.roundToPx() }
                assertEquals(scenario, systemHeight + gap, viewport.bottom - bar.bottom, 1f)
                assertEquals(scenario, gap, bar.top - last.bottom, 1f)
            }
        }
    }
}
