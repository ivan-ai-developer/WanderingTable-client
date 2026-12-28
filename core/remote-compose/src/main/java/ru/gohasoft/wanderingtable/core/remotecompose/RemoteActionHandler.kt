package ru.gohasoft.wanderingtable.core.remotecompose

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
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
fun rememberRemoteActionHandler(): RemoteActionHandler {
    val context = LocalContext.current
    return remember(context) {
        RemoteActionHandler { action ->
            if (!context.openRemoteAction(action)) {
                val message = when (action) {
                    is RemoteAction.Dial -> context.getString(R.string.remote_no_dialer, action.number)
                    is RemoteAction.OpenUrl -> context.getString(R.string.remote_no_browser)
                }
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
        }
    }
}
