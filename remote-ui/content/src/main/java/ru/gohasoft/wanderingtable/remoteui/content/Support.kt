package ru.gohasoft.wanderingtable.remoteui.content

import android.content.Context
import android.content.res.Configuration.UI_MODE_NIGHT_YES
import ru.gohasoft.wanderingtable.remoteui.authoring.dial
import androidx.compose.remote.creation.compose.layout.RemoteAlignment
import androidx.compose.remote.creation.compose.layout.RemoteBox
import androidx.compose.remote.creation.compose.layout.RemoteColumn
import androidx.compose.remote.creation.compose.layout.RemoteComposable
import androidx.compose.remote.creation.compose.layout.RemoteImage
import androidx.compose.remote.creation.compose.layout.RemoteText
import androidx.compose.remote.creation.compose.modifier.RemoteModifier
import androidx.compose.remote.creation.compose.modifier.RemoteRole
import androidx.compose.remote.creation.compose.modifier.background
import androidx.compose.remote.creation.compose.modifier.clickable
import androidx.compose.remote.creation.compose.modifier.clip
import androidx.compose.remote.creation.compose.modifier.contentDescription
import androidx.compose.remote.creation.compose.modifier.fillMaxWidth
import androidx.compose.remote.creation.compose.modifier.padding
import androidx.compose.remote.creation.compose.modifier.semantics
import androidx.compose.remote.creation.compose.modifier.size
import androidx.compose.remote.creation.compose.shapes.RemoteRoundedCornerShape
import androidx.compose.remote.creation.compose.state.rdp
import androidx.compose.remote.creation.compose.state.rs
import androidx.compose.remote.creation.compose.state.rsp
import androidx.compose.remote.creation.compose.text.RemoteFontWeight
import androidx.compose.remote.creation.compose.text.RemoteTextAlign
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import ru.gohasoft.wanderingtable.remoteui.authoring.DocumentPreview
import ru.gohasoft.wanderingtable.remoteui.authoring.DocumentResources
import ru.gohasoft.wanderingtable.remoteui.authoring.captureScreen
import ru.gohasoft.wanderingtable.remoteui.authoring.toRemoteColor

const val SUPPORT_PHONE = "+7 322 888 22 08"

suspend fun captureSupport(
    context: Context,
    dark: Boolean,
    phone: String,
    onString: (Int) -> Unit = {},
): ByteArray = captureScreen(context, dark, onString) { Support(it, phone) }

@Composable
@RemoteComposable
private fun Support(resources: DocumentResources, phone: String) {
    val colors = resources.colors
    RemoteColumn(
        modifier = RemoteModifier.fillMaxWidth(),
        horizontalAlignment = RemoteAlignment.CenterHorizontally,
    ) {
        val description = resources.string(R.string.support_image).rs
        RemoteImage(
            bitmap = resources.image(R.drawable.headset),
            contentDescription = description,
            modifier = RemoteModifier.size(224.rdp, 168.rdp).semantics { contentDescription = description },
        )
        RemoteText(
            text = resources.string(R.string.support_heading).rs,
            modifier = RemoteModifier.fillMaxWidth().padding(top = 24.rdp),
            fontSize = 24.rsp,
            fontWeight = RemoteFontWeight.Bold,
            textAlign = RemoteTextAlign.Center,
            color = colors.onSurface.toRemoteColor(),
        )
        RemoteText(
            text = resources.string(R.string.support_description, phone).rs,
            modifier = RemoteModifier.fillMaxWidth().padding(top = 12.rdp, bottom = 24.rdp),
            fontSize = 16.rsp,
            textAlign = RemoteTextAlign.Center,
            color = colors.onSurfaceVariant.toRemoteColor(),
        )
        CallButton(resources, resources.string(R.string.support_call), phone)
    }
}

@Composable
@RemoteComposable
internal fun CallButton(resources: DocumentResources, label: String, phone: String) {
    val colors = resources.colors
    RemoteBox(
        modifier = RemoteModifier.fillMaxWidth()
            .clip(RemoteRoundedCornerShape(28.rdp))
            .background(colors.secondary.toRemoteColor())
            .clickable(dial(phone), role = RemoteRole.Button)
            .padding(horizontal = 24.rdp, vertical = 16.rdp),
        contentAlignment = RemoteAlignment.Center,
    ) {
        RemoteText(
            text = label.rs,
            fontSize = 16.rsp,
            fontWeight = RemoteFontWeight.Bold,
            textAlign = RemoteTextAlign.Center,
            color = colors.onSecondary.toRemoteColor(),
        )
    }
}

@Preview(name = "EN light", locale = "en", widthDp = 392, heightDp = 560)
@Preview(name = "RU light", locale = "ru", widthDp = 392, heightDp = 560)
@Preview(name = "EN dark", locale = "en", uiMode = UI_MODE_NIGHT_YES, widthDp = 392, heightDp = 560)
@Preview(name = "RU dark", locale = "ru", uiMode = UI_MODE_NIGHT_YES, widthDp = 392, heightDp = 560)
@Composable
private fun SupportPreview() = DocumentPreview(SUPPORT_PHONE) { context, dark ->
    captureSupport(context, dark, SUPPORT_PHONE)
}
