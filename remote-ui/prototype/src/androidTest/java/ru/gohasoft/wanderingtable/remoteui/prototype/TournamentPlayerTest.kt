package ru.gohasoft.wanderingtable.remoteui.prototype

import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.remote.creation.compose.layout.RemoteText
import androidx.compose.remote.creation.compose.modifier.RemoteModifier
import androidx.compose.remote.creation.compose.modifier.clickable
import androidx.compose.remote.creation.compose.state.rs
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import ru.gohasoft.wanderingtable.core.domain.model.remoteui.RemoteAction
import ru.gohasoft.wanderingtable.remoteui.authoring.captureNewsDetail
import ru.gohasoft.wanderingtable.remoteui.authoring.captureScreen
import ru.gohasoft.wanderingtable.remoteui.authoring.openUrl
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.Locale
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteDocument
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteUiPlayer
import ru.gohasoft.wanderingtable.remoteui.authoring.NewsPreview
import ru.gohasoft.wanderingtable.remoteui.authoring.captureNews
import ru.gohasoft.wanderingtable.remoteui.content.R
import ru.gohasoft.wanderingtable.remoteui.content.summerTournament

class TournamentPlayerTest {
    @get:Rule val compose = createComposeRule()

    @Test fun englishLight() = verify("en", dark = false)
    @Test fun englishDark() = verify("en", dark = true)
    @Test fun russianLight() = verify("ru", dark = false)
    @Test fun russianDark() = verify("ru", dark = true)

    @Test
    fun detailAndLinkDispatchTypedActionsWithoutLaunchingExternalApps() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val link = "https://example.org/tournament"
        val detail = runBlocking { captureNewsDetail(app, summerTournament, dark = false) }
        val url = runBlocking {
            captureScreen(app, dark = false) {
                RemoteText(text = link.rs, modifier = RemoteModifier.clickable(openUrl(link)))
            }
        }
        val current = mutableStateOf(requireNotNull(RemoteDocument.decode(detail)))
        val actions = mutableListOf<RemoteAction>()
        compose.setContent {
            Box(Modifier.width(320.dp).verticalScroll(rememberScrollState())) {
                RemoteUiPlayer(current.value, actionHandler = { actions.add(it) })
            }
        }
        compose.onNodeWithText(app.getString(R.string.summer_call)).performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(listOf(RemoteAction.Dial("+79108202600")), actions)
            current.value = requireNotNull(RemoteDocument.decode(url))
        }
        compose.onNodeWithText(link).performScrollTo().performClick()
        compose.runOnIdle { assertEquals(RemoteAction.OpenUrl(link), actions.single { it is RemoteAction.OpenUrl }) }
    }

    private fun verify(language: String, dark: Boolean) {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val config = Configuration(app.resources.configuration).apply {
            setLocale(Locale.forLanguageTag(language))
            uiMode = if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        }
        val context = app.createConfigurationContext(config)
        val bytes = runBlocking { captureNews(context, summerTournament, dark) }
        val document = requireNotNull(RemoteDocument.decode(bytes))
        val preview = mutableStateOf(false)
        compose.setContent {
            CompositionLocalProvider(LocalContext provides context, LocalConfiguration provides config) {
                Box(Modifier.width(352.dp).height(168.dp).testTag("tournament")) {
                    if (preview.value) NewsPreview(summerTournament) else RemoteUiPlayer(document)
                }
            }
        }
        compose.onNodeWithText(context.getString(R.string.summer_title)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.summer_caption)).assertIsDisplayed()
        compose.onNodeWithContentDescription(context.getString(R.string.summer_trophy)).assertIsDisplayed()

        compose.runOnIdle { preview.value = true }
        val image = compose.onNodeWithTag("tournament").captureToImage().asAndroidBitmap()
        val theme = if (dark) "dark" else "light"
        File(app.cacheDir, "tournament-$language-$theme.png").outputStream().use {
            image.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
