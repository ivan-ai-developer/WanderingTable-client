package ru.gohasoft.wanderingtable.feature.main.screen.settings

import android.Manifest
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.edit
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import kotlinx.serialization.Serializable
import ru.gohasoft.wanderingtable.core.presentation.navigation.screen.compose.ComposableScreen
import ru.gohasoft.wanderingtable.core.presentation.viewmodel.MviContent
import ru.gohasoft.wanderingtable.core.uikit.components.appbar.BackTopBar
import ru.gohasoft.wanderingtable.core.uikit.components.list.MenuRow
import ru.gohasoft.wanderingtable.core.uikit.components.section.SectionCaption
import ru.gohasoft.wanderingtable.core.uikit.components.state.LoadingState
import ru.gohasoft.wanderingtable.core.uikit.components.toggle.ToggleSwitch
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableRadius
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableSpacing
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableTheme
import ru.gohasoft.wanderingtable.feature.main.R
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsEffect.CheckPermissionHistory
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsEffect.OpenChannelSettings
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsEffect.OpenSystemSettings
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsEffect.RequestPermission
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsEvent.OnAddGameClick
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsEvent.OnAppSettingsReturned
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsEvent.OnBackClick
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsEvent.OnChannelSettingsConfirmed
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsEvent.OnChannelSettingsDismissed
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsEvent.OnClubNewsChanged
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsEvent.OnGameInvitesChanged
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsEvent.OnGamePicked
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsEvent.OnGamePickerDismissed
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsEvent.OnGameRemindersChanged
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsEvent.OnPermissionHistoryReceived
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsEvent.OnPermissionResult
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsEvent.OnPermissionSettingsConfirmed
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsEvent.OnPermissionSettingsDismissed
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsEvent.OnPushEnabledChanged
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsEvent.OnSystemSettingsChanged
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsEvent.OnWatchedGameChanged
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsEvent.OnWatchedGameRemovalConfirmed
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsEvent.OnWatchedGameRemovalDismissed
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsEvent.OnWatchedGameRemoved

@Serializable
internal data object NotificationSettingsScreen : ComposableScreen() {
    @Composable
    override fun Content() {
        NotificationSettingsRoute(hiltViewModel<NotificationSettingsViewModel>())
    }
}

@Composable
private fun NotificationSettingsRoute(viewModel: NotificationSettingsViewModel) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val permissionHistory = remember(context) {
        context.getSharedPreferences("notification_permission", Context.MODE_PRIVATE)
    }
    ObserveNotificationSettings(viewModel::onEvent)

    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            result[Manifest.permission.POST_NOTIFICATIONS]
        } else {
            true
        }?.let { granted ->
            permissionHistory.edit { putBoolean("denied", !granted) }
            viewModel.onEvent(OnPermissionResult(granted))
        }
    }

    val appSettings = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        val granted = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (granted) permissionHistory.edit { remove("denied") }
        viewModel.onEvent(OnAppSettingsReturned(granted))
    }

    val channelSettings = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.onEvent(OnSystemSettingsChanged)
    }

    MviContent(
        viewModel = viewModel,
        onEffect = { effect ->
            when (effect) {
                CheckPermissionHistory -> {
                    val wasDenied = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            (permissionHistory.getBoolean("denied", false) ||
                            (activity != null && ActivityCompat.shouldShowRequestPermissionRationale(
                                activity,
                                Manifest.permission.POST_NOTIFICATIONS,
                            )))
                    viewModel.onEvent(OnPermissionHistoryReceived(wasDenied))
                }

                RequestPermission ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permission.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
                    }

                OpenSystemSettings -> appSettings.launch(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                )

                is OpenChannelSettings -> channelSettings.launch(
                    Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        .putExtra(Settings.EXTRA_CHANNEL_ID, effect.channelId),
                )
            }
        },
    ) { state ->
        NotificationSettingsContent(
            state = state,
            onEvent = ::onEvent,
            showPushSwitch = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
        )
    }
}

/** Refreshes after system settings and while this screen receives channel change broadcasts. */
@Composable
private fun ObserveNotificationSettings(onEvent: (NotificationSettingsEvent) -> Unit) {
    val context = LocalContext.current
    LifecycleResumeEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                onEvent(OnSystemSettingsChanged)
            }
        }
        val filter = IntentFilter().apply {
            addAction(NotificationManager.ACTION_NOTIFICATION_CHANNEL_BLOCK_STATE_CHANGED)
            addAction(NotificationManager.ACTION_NOTIFICATION_CHANNEL_GROUP_BLOCK_STATE_CHANGED)
            addAction(NotificationManager.ACTION_APP_BLOCK_STATE_CHANGED)
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onEvent(OnSystemSettingsChanged)
        onPauseOrDispose { context.unregisterReceiver(receiver) }
    }
}

@Composable
private fun NotificationSettingsContent(
    state: NotificationSettingsState,
    onEvent: (NotificationSettingsEvent) -> Unit,
    showPushSwitch: Boolean = true,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        BackTopBar(
            onBack = { onEvent(OnBackClick) },
            title = stringResource(R.string.notification_settings_title),
            backContentDescription = stringResource(R.string.main_action_back),
        )

        if (state.isLoading) {
            LoadingState()
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(WanderingTableSpacing.m),
            verticalArrangement = Arrangement.spacedBy(WanderingTableSpacing.m),
        ) {
            if (showPushSwitch) {
                item(key = "master") {
                    SettingCard(
                        title = stringResource(R.string.notification_settings_push_title),
                        subtitle = stringResource(R.string.notification_settings_push_subtitle),
                        checked = state.canPostNotifications && state.pushEnabled,
                        onCheckedChange = { onEvent(OnPushEnabledChanged(it)) },
                    )
                }
            }

            item(key = "activity_header") {
                SectionCaption(stringResource(R.string.notification_settings_section_activity))
            }
            item(key = "invites") {
                SettingCard(
                    title = stringResource(R.string.notification_settings_opponent_matches),
                    checked = state.gameInvites,
                    onCheckedChange = { onEvent(OnGameInvitesChanged(it)) },
                )
            }
            item(key = "news") {
                SettingCard(
                    title = stringResource(R.string.notification_settings_news),
                    checked = state.clubNews,
                    onCheckedChange = { onEvent(OnClubNewsChanged(it)) },
                )
            }
            item(key = "reminders") {
                SettingCard(
                    title = stringResource(R.string.notification_settings_reminders),
                    checked = state.gameReminders,
                    onCheckedChange = { onEvent(OnGameRemindersChanged(it)) },
                )
            }

            item(key = "watched_header") {
                SectionCaption(stringResource(R.string.notification_settings_section_watched))
            }
            items(items = state.watchedGames, key = WatchedGameUi::id) { game ->
                SettingCard(
                    title = game.name,
                    checked = game.id !in state.mutedGameIds,
                    onCheckedChange = { onEvent(OnWatchedGameChanged(game.id, it)) },
                    trailing = {
                        IconButton(onClick = { onEvent(OnWatchedGameRemoved(game.id)) }) {
                            Icon(
                                Icons.Default.Clear,
                                contentDescription = stringResource(R.string.notification_settings_remove_game),
                            )
                        }
                    },
                )
            }
            item(key = "add_game") {
                MenuRow(
                    modifier = Modifier.fillMaxWidth(),
                    title = stringResource(R.string.notification_settings_add_game),
                    onClick = { onEvent(OnAddGameClick) },
                )
            }
        }
    }

    state.gamePendingRemoval?.let { game ->
        AlertDialog(
            onDismissRequest = { onEvent(OnWatchedGameRemovalDismissed) },
            title = { Text(stringResource(R.string.notification_settings_remove_game)) },
            text = { Text(stringResource(R.string.notification_settings_remove_game_message, game.name)) },
            confirmButton = {
                TextButton(onClick = { onEvent(OnWatchedGameRemovalConfirmed) }) {
                    Text(stringResource(R.string.notification_settings_remove_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(OnWatchedGameRemovalDismissed) }) {
                    Text(stringResource(R.string.main_action_cancel))
                }
            },
        )
    }

    state.channelSettingsDialog?.let { dialog ->
        AlertDialog(
            onDismissRequest = { onEvent(OnChannelSettingsDismissed) },
            title = {
                Text(
                    stringResource(
                        if (dialog.enable) R.string.notification_settings_enable_channel
                        else R.string.notification_settings_disable_channel,
                    ),
                )
            },
            text = {
                Text(
                    stringResource(
                        R.string.notification_settings_channel_message,
                        dialog.channel.name,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = { onEvent(OnChannelSettingsConfirmed) }) {
                    Text(stringResource(R.string.notification_settings_open_settings))
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(OnChannelSettingsDismissed) }) {
                    Text(stringResource(R.string.notification_settings_skip))
                }
            },
        )
    }

    if (state.isPermissionSettingsDialogVisible) {
        AlertDialog(
            onDismissRequest = { onEvent(OnPermissionSettingsDismissed) },
            title = { Text(stringResource(R.string.notification_settings_permission_title)) },
            text = { Text(stringResource(R.string.notification_settings_permission_message)) },
            confirmButton = {
                TextButton(onClick = { onEvent(OnPermissionSettingsConfirmed) }) {
                    Text(stringResource(R.string.notification_settings_open_settings))
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(OnPermissionSettingsDismissed) }) {
                    Text(stringResource(R.string.main_action_cancel))
                }
            },
        )
    }

    if (state.isGamePickerVisible) {
        GamePickerSheet(
            games = state.pickableGames,
            onGamePicked = { gameId -> onEvent(OnGamePicked(gameId)) },
            onDismiss = { onEvent(OnGamePickerDismissed) },
        )
    }
}

@Composable
private fun SettingCard(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surface,
                RoundedCornerShape(WanderingTableRadius.m),
            )
            .padding(WanderingTableSpacing.m),
        horizontalArrangement = Arrangement.spacedBy(WanderingTableSpacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(WanderingTableSpacing.xs),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        ToggleSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
        trailing()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GamePickerSheet(
    games: List<WatchedGameUi>,
    onGamePicked: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        LazyColumn(
            modifier = Modifier.navigationBarsPadding(),
            contentPadding = PaddingValues(
                start = WanderingTableSpacing.l,
                end = WanderingTableSpacing.l,
                bottom = WanderingTableSpacing.l,
            ),
            verticalArrangement = Arrangement.spacedBy(WanderingTableSpacing.s),
        ) {
            item(key = "title") {
                Text(
                    text = stringResource(R.string.notification_settings_picker_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            items(items = games, key = WatchedGameUi::id) { game ->
                MenuRow(
                    modifier = Modifier.fillMaxWidth(),
                    title = game.name,
                    onClick = { onGamePicked(game.id) },
                )
            }
        }
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NotificationSettingsContentPreview() {
    WanderingTableTheme {
        NotificationSettingsContent(
            state = NotificationSettingsState(
                isLoading = false,
                watchedGames = listOf(
                    WatchedGameUi(id = "1", name = "Catan"),
                    WatchedGameUi(id = "2", name = "Chess"),
                ),
            ),
            onEvent = {},
        )
    }
}
