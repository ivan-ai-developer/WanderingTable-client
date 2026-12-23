package ru.gohasoft.wanderingtable.feature.main

import androidx.compose.foundation.layout.PaddingValues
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
import ru.gohasoft.wanderingtable.feature.main.model.NewsItemUi
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.home.HomeEvent
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.home.HomeScreenContent
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.home.HomeState

class HomeNewsScreenTest {
    @get:Rule val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val rows = List(20) {
        NewsItemUi("post-$it", "Post $it", "Summary", "Body", "22.12.2026", TextResource.DynamicString("Club"))
    }

    @Test
    fun onlyScrollingToTheEndOfTheExpandedListRequestsMoreNews() {
        val state = mutableStateOf(HomeState(news = rows, isLoading = false, nextNewsPage = 1))
        val events = mutableListOf<HomeEvent>()
        compose.setContent {
            WanderingTableTheme {
                HomeScreenContent(
                    state = state.value,
                    onEvent = { events.add(it) },
                    hasUnreadNotifications = false,
                    onBellClick = {},
                    contentPadding = PaddingValues(),
                )
            }
        }
        compose.onNodeWithText(context.getString(R.string.home_news_see_all), ignoreCase = true).performClick()
        compose.runOnIdle {
            assertEquals(HomeEvent.OnSeeAllNewsClick, events.single())
            state.value = state.value.copy(showAllNews = true)
        }
        compose.onNodeWithText("Post 0").assertIsDisplayed()
        compose.runOnIdle { assertEquals(1, events.size) }
        val list = compose.onNode(hasScrollToIndexAction())
        val footerIndex = rows.size + 2 // Hero and news header precede the posts.
        list.performScrollToIndex(footerIndex)
        compose.runOnIdle {
            assertEquals(HomeEvent.OnLoadNewsPage(1), events.last())
            state.value = state.value.copy(nextPageError = TextResource.StringResource(R.string.main_error_no_internet))
        }
        list.performScrollToIndex(footerIndex)
        compose.onNodeWithText(context.getString(R.string.main_action_retry), ignoreCase = true).performClick()
        compose.runOnIdle {
            assertEquals(listOf(HomeEvent.OnLoadNewsPage(1), HomeEvent.OnLoadNewsPage(1)), events.drop(1))
            state.value = state.value.copy(
                news = rows + rows.first().copy(id = "last", title = "Last post"),
                nextNewsPage = null,
                nextPageError = null,
            )
        }
        list.performScrollToIndex(footerIndex)
        compose.onNodeWithText("Last post").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(HomeEvent.OnNewsClick("last"), events.last()) }
    }
}
