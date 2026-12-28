package ru.gohasoft.wanderingtable.feature.main

import android.content.res.Configuration
import android.os.Debug
import android.os.SystemClock
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import ru.gohasoft.wanderingtable.core.domain.model.remoteui.RemoteUiVariant
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteDocumentSource
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableTheme
import ru.gohasoft.wanderingtable.feature.main.components.NewsDocumentState
import ru.gohasoft.wanderingtable.feature.main.model.NewsItemUi
import ru.gohasoft.wanderingtable.feature.main.screen.newsdetail.NewsDetailContent
import ru.gohasoft.wanderingtable.feature.main.screen.newsdetail.NewsDetailState
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.home.FeedNewsCard
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.home.HomeEvent
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.home.HomeScreenContent
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.home.HomeState

class RemoteNewsCardTest {
    @get:Rule val compose = createComposeRule()

    private val item = NewsItemUi(
        "n", "Native", "Summary", "Body", "24.12.2026", TextResource.DynamicString("Club"),
        cardDocumentId = "club-card",
    )
    private val events = mutableListOf<HomeEvent>()
    private val variant = RemoteUiVariant("club-card", "en", false)

    private fun source(name: String): RemoteDocumentSource {
        val assets = InstrumentationRegistry.getInstrumentation().context.assets
        return requireNotNull(RemoteDocumentSource.decode(assets.open(name).use { it.readBytes() }))
    }

    @Test
    fun nativeFallbackAndRemoteContentBothOpenTheSamePostWithoutRepeatedLoads() {
        val cards = mutableStateOf(emptyMap<RemoteUiVariant, NewsDocumentState>())
        val current = mutableStateOf(item)
        compose.setContent {
            val config = Configuration(LocalConfiguration.current).apply {
                setLocale(Locale.ENGLISH)
                uiMode = Configuration.UI_MODE_NIGHT_NO
            }
            CompositionLocalProvider(LocalConfiguration provides config) {
                WanderingTableTheme {
                    FeedNewsCard(current.value, cards.value, events::add)
                }
            }
        }
        compose.onNodeWithText("Native").assertDoesNotExist()
        compose.runOnIdle { cards.value = mapOf(variant to NewsDocumentState.Loading) }
        compose.onNodeWithText("Native").assertDoesNotExist()
        compose.runOnIdle { cards.value = mapOf(variant to NewsDocumentState.Fallback) }
        compose.onNodeWithText("Native").performClick()
        val remote = source("card-en-light.rc")
        compose.runOnIdle { cards.value = mapOf(variant to NewsDocumentState.Ready(remote)) }
        compose.onNodeWithText("Saturday at the club", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Native").assertDoesNotExist()
        repeat(5) { index -> compose.runOnIdle { current.value = item.copy(excerpt = "Summary $index") } }
        compose.onNodeWithContentDescription("Native, Summary 4, 24.12.2026").performClick()
        compose.runOnIdle {
            assertEquals(listOf(HomeEvent.OnCardShown(variant)), events.filterIsInstance<HomeEvent.OnCardShown>())
            assertEquals(List(2) { HomeEvent.OnNewsClick("n") }, events.filterIsInstance<HomeEvent.OnNewsClick>())
            cards.value = emptyMap()
        }
        compose.onNodeWithText("Native").assertDoesNotExist()
        compose.runOnIdle { current.value = item.copy(cardDocumentId = null) }
        compose.onNodeWithText("Native").assertIsDisplayed()
        compose.runOnIdle { assertEquals(HomeEvent.OnCardHidden(variant), events.last()) }
    }

    @Test
    fun detailWaitsForItsOwnVariantAndOnlyFallsBackAfterFailureOrWithoutAnId() {
        val news = item.copy(detailDocumentId = "story")
        val detail = variant.copy(id = "story")
        val state = mutableStateOf(NewsDetailState(isLoading = false, news = news))
        compose.setContent {
            val config = Configuration(LocalConfiguration.current).apply {
                setLocale(Locale.ENGLISH)
                uiMode = Configuration.UI_MODE_NIGHT_NO
            }
            CompositionLocalProvider(LocalConfiguration provides config) {
                WanderingTableTheme { NewsDetailContent(state.value) {} }
            }
        }
        compose.onNodeWithText("Native").assertDoesNotExist()
        compose.runOnIdle { state.value = state.value.copy(variant = detail) }
        compose.onNodeWithText("Native").assertDoesNotExist()
        val ready = NewsDocumentState.Ready(source("card-en-light.rc"))
        compose.runOnIdle { state.value = state.value.copy(document = ready) }
        compose.onNodeWithText("Saturday at the club", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Native").assertDoesNotExist()
        compose.runOnIdle { state.value = state.value.copy(variant = detail.copy(dark = true)) }
        compose.onNodeWithText("Saturday at the club", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText("Native").assertDoesNotExist()
        compose.runOnIdle { state.value = state.value.copy(variant = detail, document = NewsDocumentState.Fallback) }
        compose.onNodeWithText("Native").assertIsDisplayed()
        compose.runOnIdle { state.value = NewsDetailState(isLoading = false, news = item) }
        compose.onNodeWithText("Native").assertIsDisplayed()
    }

    @Test
    fun narrowCardWithLongTranslationAndLargeFontChangesLocaleAndThemeInPlace() {
        val dark = mutableStateOf(false)
        val russian = variant.copy(language = "ru", dark = true)
        val cards = mapOf(variant to NewsDocumentState.Ready(source("card-en-light.rc")), russian to NewsDocumentState.Ready(source("card-ru-dark.rc")))
        compose.setContent {
            val config = Configuration(LocalConfiguration.current).apply {
                setLocale(if (dark.value) Locale.forLanguageTag("ru") else Locale.ENGLISH)
                uiMode = if (dark.value) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
            }
            CompositionLocalProvider(
                LocalConfiguration provides config,
                LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.5f),
            ) {
                WanderingTableTheme(darkTheme = dark.value) {
                    Box(Modifier.width(280.dp)) { FeedNewsCard(item, cards, events::add) }
                }
            }
        }
        compose.onNodeWithText("Saturday at the club", useUnmergedTree = true).assertIsDisplayed()
        compose.runOnIdle { dark.value = true }
        compose.onNodeWithText("Суббота в клубе", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("перед началом партии", substring = true, useUnmergedTree = true).assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(
                listOf(HomeEvent.OnCardShown(variant), HomeEvent.OnCardHidden(variant), HomeEvent.OnCardShown(russian)),
                events,
            )
        }
    }

    @Test
    fun mixedFeedScrollsBackToRemoteContentWithBoundedActiveRows() {
        val rows = List(40) { index ->
            item.copy(id = "post-$index", title = "Post $index", cardDocumentId = if (index % 2 == 0) "club-card" else null)
        }
        val state = HomeState(
            isLoading = false, news = rows, showAllNews = true,
            cards = mapOf(variant to NewsDocumentState.Ready(source("card-en-light.rc"))),
        )
        compose.setContent {
            val config = Configuration(LocalConfiguration.current).apply {
                setLocale(Locale.ENGLISH)
                uiMode = Configuration.UI_MODE_NIGHT_NO
            }
            CompositionLocalProvider(LocalConfiguration provides config) {
                WanderingTableTheme {
                    HomeScreenContent(state, events::add, false, {}, PaddingValues())
                }
            }
        }
        val list = compose.onNode(hasScrollToIndexAction())
        list.performScrollToIndex(2)
        compose.waitForIdle()
        val startPss = Debug.getPss()
        val start = SystemClock.elapsedRealtime()
        for (index in 2..40 step 2) list.performScrollToIndex(index)
        list.performScrollToIndex(41)
        compose.onNodeWithText("Post 39").assertIsDisplayed()
        list.performScrollToIndex(2)
        compose.waitUntil(5_000) {
            compose.onAllNodes(androidx.compose.ui.test.hasContentDescription("Post 0", substring = true))
                .fetchSemanticsNodes().isNotEmpty()
        }
        val elapsed = SystemClock.elapsedRealtime() - start
        Log.i("RemoteNewsTest", "22 scrolls: $elapsed ms, PSS: $startPss -> ${Debug.getPss()} KiB")
        compose.onNodeWithContentDescription("Post 0, Summary, 24.12.2026").performClick()
        compose.runOnIdle {
            assertTrue(HomeEvent.OnNewsClick("post-0") in events)
            var attached = 0
            for (event in events) {
                if (event is HomeEvent.OnCardShown) attached++
                if (event is HomeEvent.OnCardHidden) attached--
                assertTrue("Unexpected attached count $attached", attached in 0..10)
            }
        }
    }
}
