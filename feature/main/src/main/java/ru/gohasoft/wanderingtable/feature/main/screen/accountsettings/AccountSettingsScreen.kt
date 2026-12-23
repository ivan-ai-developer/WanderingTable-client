package ru.gohasoft.wanderingtable.feature.main.screen.accountsettings

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.dropUnlessResumed
import kotlinx.serialization.Serializable
import ru.gohasoft.wanderingtable.core.presentation.navigation.screen.compose.ComposableScreen
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.getText
import ru.gohasoft.wanderingtable.core.presentation.viewmodel.MviContent
import ru.gohasoft.wanderingtable.core.uikit.components.appbar.BackTopBar
import ru.gohasoft.wanderingtable.core.uikit.components.button.PrimaryButton
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableSpacing
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableTheme
import ru.gohasoft.wanderingtable.feature.main.R

@Serializable
internal data object AccountSettingsScreen : ComposableScreen() {
    @Composable
    override fun Content() {
        MviContent(hiltViewModel<AccountSettingsViewModel>()) { state ->
            BackHandler(enabled = state.isBusy) { }
            AccountSettingsContent(state, ::onEvent)
        }
    }
}

@Composable
internal fun AccountSettingsContent(
    state: AccountSettingsState,
    onEvent: (AccountSettingsEvent) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        BackTopBar(
            onBack = dropUnlessResumed { onEvent(AccountSettingsEvent.OnBackClick) },
            title = stringResource(R.string.account_settings_title),
            backContentDescription = stringResource(R.string.main_action_back),
        )
        if (state.isBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(WanderingTableSpacing.m),
            verticalArrangement = Arrangement.spacedBy(WanderingTableSpacing.m),
        ) {
            AvatarPicker(
                name = state.name,
                initials = state.initials,
                avatarUrl = state.avatarUrl,
                enabled = !state.isBusy,
                onPhotoPicked = { onEvent(AccountSettingsEvent.OnPhotoPicked(it)) },
            )
            HorizontalDivider()
            Text(
                text = stringResource(R.string.account_password_heading),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            PasswordField(
                label = stringResource(R.string.account_password_current),
                value = state.currentPassword,
                error = state.currentPasswordError?.getText(),
                enabled = !state.isBusy,
                onValueChange = { onEvent(AccountSettingsEvent.OnCurrentPasswordChanged(it)) },
            )
            PasswordField(
                label = stringResource(R.string.account_password_new),
                value = state.newPassword,
                error = state.newPasswordError?.getText(),
                hint = stringResource(R.string.account_password_rules),
                enabled = !state.isBusy,
                onValueChange = { onEvent(AccountSettingsEvent.OnNewPasswordChanged(it)) },
            )
            PasswordField(
                label = stringResource(R.string.account_password_confirm),
                value = state.confirmation,
                error = state.confirmationError?.getText(),
                enabled = !state.isBusy,
                onValueChange = { onEvent(AccountSettingsEvent.OnConfirmationChanged(it)) },
            )
            Text(
                text = stringResource(R.string.account_password_sign_in),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PrimaryButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(R.string.account_password_submit),
                enabled = !state.isBusy,
                onClick = { onEvent(AccountSettingsEvent.OnChangePasswordClick) },
            )
            HorizontalDivider(modifier = Modifier.padding(top = WanderingTableSpacing.s))
            TextButton(
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isBusy,
                onClick = { onEvent(AccountSettingsEvent.OnDeleteClick) },
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Text(
                    text = stringResource(R.string.account_delete),
                    modifier = Modifier.padding(start = WanderingTableSpacing.s),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }

    if (state.confirmDeletion) {
        AlertDialog(
            onDismissRequest = { onEvent(AccountSettingsEvent.OnDeleteDismissed) },
            title = { Text(stringResource(R.string.account_delete_title)) },
            text = { Text(stringResource(R.string.account_delete_message)) },
            dismissButton = {
                TextButton(onClick = { onEvent(AccountSettingsEvent.OnDeleteDismissed) }) {
                    Text(stringResource(R.string.main_action_cancel))
                }
            },
            confirmButton = {
                TextButton(onClick = { onEvent(AccountSettingsEvent.OnDeleteConfirmed) }) {
                    Text(stringResource(R.string.account_delete_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
        )
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AccountSettingsPreview() {
    WanderingTableTheme {
        AccountSettingsContent(AccountSettingsState(name = "Alex Novak", initials = "AN")) {}
    }
}
