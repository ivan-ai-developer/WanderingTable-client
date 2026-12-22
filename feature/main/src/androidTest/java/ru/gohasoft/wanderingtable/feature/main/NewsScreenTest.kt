package ru.gohasoft.wanderingtable.feature.main

import android.graphics.Bitmap
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableTheme
import ru.gohasoft.wanderingtable.feature.main.model.NewsItemUi
import ru.gohasoft.wanderingtable.feature.main.screen.createnews.CreateNewsContent
import ru.gohasoft.wanderingtable.feature.main.screen.createnews.CreateNewsEvent
import ru.gohasoft.wanderingtable.feature.main.screen.createnews.CreateNewsState
import ru.gohasoft.wanderingtable.feature.main.screen.newsdetail.NewsDetailContent
import ru.gohasoft.wanderingtable.feature.main.screen.newsdetail.NewsDetailEvent
import ru.gohasoft.wanderingtable.feature.main.screen.newsdetail.NewsDetailState

class NewsScreenTest {
    @get:Rule val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val imageDescription = context.getString(R.string.news_image_description)

    @Test
    fun textPostHasNoCoverAndOnlyAnEditorGetsThePencil() {
        val news = NewsItemUi("n1", "Game night", "", "Join us", "Dec 5", TextResource.DynamicString("Club"))
        val state = mutableStateOf(NewsDetailState(isLoading = false, news = news))
        var event: NewsDetailEvent? = null
        compose.setContent {
            WanderingTableTheme {
                NewsDetailContent(state.value) { event = it }
            }
        }
        val pencil = compose.onNodeWithContentDescription(context.getString(R.string.edit_news_title))
        compose.onNodeWithText(news.title).assertIsDisplayed()
        compose.onNodeWithContentDescription(imageDescription).assertDoesNotExist()
        pencil.assertDoesNotExist()
        compose.runOnIdle { state.value = state.value.copy(canEdit = true) }
        pencil.assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(NewsDetailEvent.OnEditClick, event) }
    }

    @Test
    fun editorRendersAndRemovesAPreviewWithoutLosingTheHeadline() {
        val file = File.createTempFile("cover", ".jpg", context.cacheDir)
        try {
            file.outputStream().use { out ->
                Bitmap.createBitmap(32, 18, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 85, out)
            }
            val state = mutableStateOf(
                CreateNewsState(isEditing = true, title = "Chess", imageUri = file.toURI().toString())
            )
            compose.setContent {
                WanderingTableTheme {
                    CreateNewsContent(state.value) { event ->
                        if (event == CreateNewsEvent.OnRemoveImageClick) {
                            state.value = state.value.copy(imageUri = null)
                        }
                    }
                }
            }
            compose.waitUntil(timeoutMillis = 10_000) {
                compose.onAllNodesWithContentDescription(imageDescription).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithContentDescription(imageDescription).performScrollTo().assertIsDisplayed()
            compose.onNodeWithContentDescription(context.getString(R.string.news_image_remove))
                .performScrollTo().performClick()
            compose.onNodeWithContentDescription(imageDescription).assertDoesNotExist()
            compose.onNodeWithText(context.getString(R.string.news_image_add)).performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Chess").performScrollTo().assertIsDisplayed()
        } finally {
            file.delete()
        }
    }
}
