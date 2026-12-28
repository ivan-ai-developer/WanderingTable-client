package ru.gohasoft.wanderingtable.core.remotecompose

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import ru.gohasoft.wanderingtable.core.deeplink.DeepLink
import ru.gohasoft.wanderingtable.core.domain.model.remoteui.RemoteAction

fun interface RemoteActionHandler {
    fun handle(action: RemoteAction)
}

internal fun dispatchRemoteAction(id: Int, metadata: String?, handler: RemoteActionHandler?) {
    if (handler != null) RemoteAction.decode(id, metadata)?.let(handler::handle)
}

/** Construct a fresh Android intent from validated data, with no extras from the document. */
fun Context.openRemoteAction(action: RemoteAction): Boolean {
    val intent = when (action) {
        is RemoteAction.Dial -> Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", action.number, null))
        is RemoteAction.OpenUrl -> Intent(Intent.ACTION_VIEW, Uri.parse(action.url))
            .addCategory(Intent.CATEGORY_BROWSABLE)
        is RemoteAction.Navigate -> return false
    }
    return try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

@Composable
fun rememberRemoteActionHandler(onNavigate: (DeepLink) -> Unit = {}): RemoteActionHandler {
    val context = LocalContext.current
    val navigate = rememberUpdatedState(onNavigate)
    return remember(context) {
        RemoteActionHandler { action ->
            when (action) {
                is RemoteAction.Navigate -> navigate.value(action.deepLink)
                is RemoteAction.Dial -> if (!context.openRemoteAction(action)) {
                    val message = context.getString(R.string.remote_no_dialer, action.number)
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                }
                is RemoteAction.OpenUrl -> if (!context.openRemoteAction(action)) {
                    Toast.makeText(context, R.string.remote_no_browser, Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
