package ru.gohasoft.wanderingtable.remoteui.authoring

import androidx.compose.remote.creation.compose.layout.RemoteComposable
import androidx.compose.remote.creation.compose.layout.RemoteText
import androidx.compose.remote.creation.compose.modifier.RemoteModifier
import androidx.compose.remote.creation.compose.modifier.fillMaxWidth
import androidx.compose.remote.creation.compose.modifier.padding
import androidx.compose.remote.creation.compose.state.RemoteColor
import androidx.compose.remote.creation.compose.state.rdp
import androidx.compose.remote.creation.compose.state.rs
import androidx.compose.remote.creation.compose.state.rsp
import androidx.compose.remote.creation.compose.text.RemoteFontWeight
import androidx.compose.remote.creation.compose.text.RemoteTextAlign
import androidx.compose.runtime.Composable

@Composable
@RemoteComposable
fun NewsHeading(title: String, color: RemoteColor) {
    RemoteText(
        text = title.rs,
        modifier = RemoteModifier.fillMaxWidth().padding(bottom = 16.rdp),
        fontSize = 28.rsp,
        fontWeight = RemoteFontWeight.Bold,
        textAlign = RemoteTextAlign.Center,
        color = color,
    )
}
