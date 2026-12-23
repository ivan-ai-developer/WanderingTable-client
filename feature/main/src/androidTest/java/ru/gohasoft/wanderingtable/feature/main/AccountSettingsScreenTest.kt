package ru.gohasoft.wanderingtable.feature.main

import android.graphics.Bitmap
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import java.io.ByteArrayOutputStream
import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableTheme
import ru.gohasoft.wanderingtable.feature.main.screen.accountsettings.AccountSettingsContent
import ru.gohasoft.wanderingtable.feature.main.screen.accountsettings.AccountSettingsEvent
import ru.gohasoft.wanderingtable.feature.main.screen.accountsettings.AccountSettingsState

class AccountSettingsScreenTest {
    @get:Rule val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun passwordFieldsAreMaskedAndPhotoCanBeReplaced() {
        val state = mutableStateOf(AccountSettingsState(name = "Alex Novak", initials = "AN"))
        compose.setContent {
            WanderingTableTheme { AccountSettingsContent(state.value) {} }
        }
        compose.onNodeWithText(context.getString(R.string.account_avatar_add)).assertIsDisplayed()
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password)).assertCountEquals(3)
        val jpeg = ByteArrayOutputStream()
        val photo = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
        photo.eraseColor(android.graphics.Color.GREEN)
        photo.compress(Bitmap.CompressFormat.JPEG, 90, jpeg)
        photo.recycle()
        val encoded = Base64.getEncoder().encodeToString(jpeg.toByteArray())
        compose.runOnIdle { state.value = state.value.copy(avatarUrl = "data:image/jpeg;base64,$encoded") }
        compose.onNodeWithText(context.getString(R.string.account_avatar_change)).assertIsDisplayed()
        // The image covers the fallback initials only once Coil has decoded the cached data URI.
        compose.waitUntil(timeoutMillis = 5_000) {
            val pixels = compose.onNodeWithText("AN").captureToImage().toPixelMap()
            val center = pixels[pixels.width / 2, pixels.height / 2]
            center.green > 0.9f && center.red < 0.1f && center.blue < 0.1f
        }
    }

    @Test
    fun deletionRequiresAnExplicitDialogAction() {
        val events = mutableListOf<AccountSettingsEvent>()
        val state = mutableStateOf(AccountSettingsState(name = "Alex Novak", initials = "AN"))
        compose.setContent {
            WanderingTableTheme {
                AccountSettingsContent(state.value) {
                    events += it
                    state.value = state.value.copy(confirmDeletion = it == AccountSettingsEvent.OnDeleteClick)
                }
            }
        }
        val delete = compose.onNodeWithText(context.getString(R.string.account_delete))
        val confirm = compose.onNodeWithText(context.getString(R.string.account_delete_confirm))
        confirm.assertDoesNotExist()
        delete.performScrollTo().performClick()
        compose.onNodeWithText(context.getString(R.string.account_delete_message)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.main_action_cancel)).performClick()
        confirm.assertDoesNotExist()
        delete.performScrollTo().performClick()
        confirm.performClick()
        compose.runOnIdle {
            assertEquals(
                listOf(
                    AccountSettingsEvent.OnDeleteClick,
                    AccountSettingsEvent.OnDeleteDismissed,
                    AccountSettingsEvent.OnDeleteClick,
                    AccountSettingsEvent.OnDeleteConfirmed,
                ),
                events,
            )
        }
    }
}
