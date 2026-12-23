package ru.gohasoft.wanderingtable.feature.main

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableTheme
import ru.gohasoft.wanderingtable.feature.main.screen.gamedetail.MemberAvatar

class MemberAvatarTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun initialsRemainUntilDecodedAndReturnForAnUnreadablePhoto() {
        val jpeg = mutableStateOf<ByteArray?>(null)
        compose.setContent {
            WanderingTableTheme {
                MemberAvatar("AL", jpeg.value, Modifier.testTag("avatar"))
            }
        }
        compose.onNodeWithText("AL").assertIsDisplayed()
        val output = ByteArrayOutputStream()
        val bitmap = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.GREEN)
        check(bitmap.compress(Bitmap.CompressFormat.JPEG, 95, output))
        bitmap.recycle()
        compose.runOnIdle { jpeg.value = output.toByteArray() }
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodesWithText("AL").fetchSemanticsNodes().isEmpty()
        }
        val pixels = compose.onNodeWithTag("avatar").captureToImage().toPixelMap()
        assertTrue(pixels[pixels.width / 2, pixels.height / 2].green > 0.9f)
        compose.runOnIdle { jpeg.value = byteArrayOf(1, 2, 3) }
        compose.onNodeWithText("AL").assertIsDisplayed()
    }
}
