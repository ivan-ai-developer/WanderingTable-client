package ru.gohasoft.wanderingtable.feature.main

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableTheme
import ru.gohasoft.wanderingtable.feature.main.model.GameHistoryItemUi
import ru.gohasoft.wanderingtable.feature.main.screen.gamehistory.GameHistoryContent
import ru.gohasoft.wanderingtable.feature.main.screen.gamehistory.GameHistoryEvent
import ru.gohasoft.wanderingtable.feature.main.screen.gamehistory.GameHistoryState

class GameHistoryScreenTest {
    @get:Rule val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val rows = List(20) {
        GameHistoryItemUi("event-$it", "Chess $it", null, "22.12.2026 18:00", 2, false)
    }

    @Test
    fun scrollingToTheEndRequestsTheNextPageAndRetryKeepsTheList() {
        val state = mutableStateOf(GameHistoryState(games = rows, isLoading = false, nextPage = 1))
        val events = mutableListOf<GameHistoryEvent>()
        compose.setContent {
            WanderingTableTheme { GameHistoryContent(state.value) { events.add(it) } }
        }
        compose.onNodeWithText("Chess 0").assertIsDisplayed()
        compose.runOnIdle { assertEquals(0, events.size) }
        val list = compose.onNode(hasScrollToIndexAction())
        list.performScrollToIndex(20)
        compose.runOnIdle {
            assertEquals(GameHistoryEvent.OnLoadPage(1), events.single())
            state.value = state.value.copy(nextPageError = TextResource.StringResource(R.string.main_error_no_internet))
        }
        list.performScrollToIndex(20)
        compose.onNodeWithText(context.getString(R.string.main_action_retry), ignoreCase = true).performClick()
        compose.runOnIdle {
            assertEquals(listOf(GameHistoryEvent.OnLoadPage(1), GameHistoryEvent.OnLoadPage(1)), events)
            state.value = GameHistoryState(games = rows + rows.first().copy(id = "last", title = "Azul"), isLoading = false)
        }
        list.performScrollToIndex(20)
        compose.onNodeWithText("Azul").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(GameHistoryEvent.OnGameClick("last"), events.last()) }
    }

    @Test
    fun finishedGamesHaveAnEmptyState() {
        compose.setContent {
            WanderingTableTheme { GameHistoryContent(GameHistoryState(isLoading = false)) {} }
        }
        compose.onNodeWithText(context.getString(R.string.game_history_empty)).assertIsDisplayed()
    }
}
