package ru.gohasoft.wanderingtable.feature.main.screen.support

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.dropUnlessResumed
import kotlinx.serialization.Serializable
import ru.gohasoft.wanderingtable.core.presentation.navigation.screen.compose.ComposableScreen
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.getText
import ru.gohasoft.wanderingtable.core.presentation.viewmodel.MviContent
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteUiPlayer
import ru.gohasoft.wanderingtable.core.remotecompose.isRemoteDialNumber
import ru.gohasoft.wanderingtable.core.uikit.components.appbar.BackTopBar
import ru.gohasoft.wanderingtable.core.uikit.components.state.LoadingState
import ru.gohasoft.wanderingtable.core.uikit.components.state.MessageState
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableSpacing
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableTheme
import ru.gohasoft.wanderingtable.feature.main.R

@Serializable
internal data object SupportScreen : ComposableScreen() {
    @Composable
    override fun Content() {
        val viewModel = hiltViewModel<SupportViewModel>()
        val context = LocalContext.current
        val language = LocalConfiguration.current.locales[0].toLanguageTag()
        val dark = isSystemInDarkTheme()
        LaunchedEffect(language, dark) {
            viewModel.onEvent(SupportEvent.OnLoad(language, dark))
        }
        MviContent(viewModel, onEffect = { effect ->
            when (effect) {
                is SupportEffect.OpenDialer -> if (!context.openDialer(effect.phoneNumber)) {
                    viewModel.onEvent(SupportEvent.OnDialerUnavailable(effect.phoneNumber))
                }
            }
        }) { state ->
            SupportContent(state, ::onEvent)
        }
    }
}

internal fun Context.openDialer(number: String): Boolean {
    return isRemoteDialNumber(number) && try {
        startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)))
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

@Composable
internal fun SupportContent(
    state: SupportState,
    onEvent: (SupportEvent) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        BackTopBar(
            onBack = dropUnlessResumed { onEvent(SupportEvent.OnBackClick) },
            title = stringResource(R.string.support_title),
            backContentDescription = stringResource(R.string.main_action_back),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(WanderingTableSpacing.l),
            contentAlignment = Alignment.Center,
        ) {
            when (state) {
                SupportState.Loading -> LoadingState()
                is SupportState.Error -> MessageState(
                    title = stringResource(R.string.support_load_error),
                    subtitle = state.message.getText(),
                    actionText = stringResource(R.string.main_action_retry),
                    onActionClick = { onEvent(SupportEvent.OnRetryClick) },
                )
                is SupportState.Ready -> Column(
                    modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (state.refreshFailed) {
                        Text(
                            text = stringResource(R.string.support_cached),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(onClick = { onEvent(SupportEvent.OnRetryClick) }) {
                            Text(stringResource(R.string.main_action_retry))
                        }
                    }
                    RemoteUiPlayer(
                        document = state.document,
                        onDial = { number -> onEvent(SupportEvent.OnCallClick(number)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, locale = "ru")
@Composable
private fun SupportPreview() {
    WanderingTableTheme {
        SupportContent(SupportState.Loading) {}
    }
}
