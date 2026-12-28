package ru.gohasoft.wanderingtable.remoteui.authoring

import androidx.compose.remote.creation.compose.action.hostAction
import androidx.compose.remote.creation.compose.layout.RemoteComposable
import androidx.compose.remote.creation.compose.state.rs
import androidx.compose.runtime.Composable
import ru.gohasoft.wanderingtable.core.domain.model.remoteui.RemoteAction

@Composable
@RemoteComposable
fun dial(number: String) = remoteAction(RemoteAction.Dial(number.replace(" ", "")))

@Composable
@RemoteComposable
fun openUrl(url: String) = remoteAction(RemoteAction.OpenUrl(url))

@Composable
@RemoteComposable
private fun remoteAction(action: RemoteAction) = hostAction(action.id, action.metadata.rs)
