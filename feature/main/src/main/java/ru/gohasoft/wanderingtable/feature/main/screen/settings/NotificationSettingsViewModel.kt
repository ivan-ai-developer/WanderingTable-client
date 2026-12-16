package ru.gohasoft.wanderingtable.feature.main.screen.settings

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.gohasoft.wanderingtable.core.domain.firstSuccessOrErrorData
import ru.gohasoft.wanderingtable.core.domain.model.game.Game
import ru.gohasoft.wanderingtable.core.domain.model.notification.NotificationSettings
import ru.gohasoft.wanderingtable.core.domain.push.NotificationChannelProvider
import ru.gohasoft.wanderingtable.core.domain.push.NotificationChannelSettings
import ru.gohasoft.wanderingtable.core.domain.push.NotificationChannelStatus
import ru.gohasoft.wanderingtable.core.domain.repository.GameRepository
import ru.gohasoft.wanderingtable.core.domain.repository.NotificationSettingsRepository
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Back
import ru.gohasoft.wanderingtable.core.presentation.navigation.router.Router
import ru.gohasoft.wanderingtable.core.presentation.viewmodel.MviViewModel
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

@HiltViewModel
internal class NotificationSettingsViewModel @Inject constructor(
    private val router: Router,
    private val settingsRepository: NotificationSettingsRepository,
    private val gameRepository: GameRepository,
    private val channelProvider: NotificationChannelProvider,
) : MviViewModel<NotificationSettingsState, NotificationSettingsEvent, NotificationSettingsEffect>() {

    private val _state = MutableStateFlow(NotificationSettingsState())
    override val state: StateFlow<NotificationSettingsState> = _state.asStateFlow()

    private var catalogue: List<Game> = emptyList()
    private lateinit var channels: NotificationChannelSettings
    private val settingsMutex = Mutex()

    init {
        refreshChannels()
        load()
    }

    override fun onEvent(event: NotificationSettingsEvent) {
        when (event) {
            OnBackClick -> router.execute(Back())
            is OnPushEnabledChanged -> {
                when {
                    !event.enabled || _state.value.canPostNotifications ->
                        update { it.copy(pushEnabled = event.enabled) }
                    else -> emitEffect(NotificationSettingsEffect.CheckPermissionHistory)
                }
            }

            is OnPermissionHistoryReceived -> {
                if (event.wasDenied) {
                    _state.update { it.copy(isPermissionSettingsDialogVisible = true) }
                } else {
                    emitEffect(NotificationSettingsEffect.RequestPermission)
                }
            }

            is OnPermissionResult -> {
                update { it.copy(pushEnabled = event.granted) }
                refreshChannels()
            }

            is OnAppSettingsReturned -> {
                if (event.notificationsEnabled) update { it.copy(pushEnabled = true) }
                refreshChannels()
            }

            OnSystemSettingsChanged -> refreshChannels()
            is OnGameInvitesChanged -> requestChannelChange(channels.opponents, event.enabled)
            is OnClubNewsChanged -> requestChannelChange(channels.clubNews, event.enabled)
            is OnGameRemindersChanged -> requestChannelChange(channels.gameReminders, event.enabled)
            is OnWatchedGameChanged -> channels.games[event.gameId]?.let {
                requestChannelChange(it, event.enabled)
            }

            OnChannelSettingsDismissed -> _state.update { it.copy(channelSettingsDialog = null) }
            OnChannelSettingsConfirmed -> {
                val channel = _state.value.channelSettingsDialog?.channel ?: return
                _state.update { it.copy(channelSettingsDialog = null) }
                emitEffect(NotificationSettingsEffect.OpenChannelSettings(channel.id))
            }

            OnAddGameClick -> _state.update { it.copy(isGamePickerVisible = true) }
            OnGamePickerDismissed -> _state.update { it.copy(isGamePickerVisible = false) }
            is OnGamePicked -> {
                _state.update { it.copy(isGamePickerVisible = false) }
                update { it.copy(watchedGameIds = it.watchedGameIds + event.gameId) }
            }

            is OnWatchedGameRemoved -> _state.update { current ->
                current.copy(gamePendingRemoval = current.watchedGames.find { it.id == event.gameId })
            }

            OnWatchedGameRemovalDismissed -> _state.update { it.copy(gamePendingRemoval = null) }
            OnWatchedGameRemovalConfirmed -> {
                val game = _state.value.gamePendingRemoval ?: return
                _state.update { it.copy(gamePendingRemoval = null) }
                update {
                    it.copy(
                        watchedGameIds = it.watchedGameIds - game.id,
                        mutedGameIds = it.mutedGameIds - game.id,
                    )
                }
            }

            OnPermissionSettingsDismissed -> _state.update {
                it.copy(isPermissionSettingsDialogVisible = false)
            }

            OnPermissionSettingsConfirmed -> {
                _state.update { it.copy(isPermissionSettingsDialogVisible = false) }
                emitEffect(NotificationSettingsEffect.OpenSystemSettings)
            }
        }
    }

    private fun requestChannelChange(channel: NotificationChannelStatus, enable: Boolean) {
        _state.update { it.copy(channelSettingsDialog = ChannelSettingsDialogUi(channel, enable)) }
    }

    private fun refreshChannels() {
        channels = channelProvider.getSettings(_state.value.watchedGames.associate { it.id to it.name })
        _state.update {
            it.copy(
                canPostNotifications = channels.notificationsEnabled,
                gameInvites = channels.opponents.enabled,
                clubNews = channels.clubNews.enabled,
                gameReminders = channels.gameReminders.enabled,
                mutedGameIds = channels.games.filterValues { channel -> !channel.enabled }.keys,
            )
        }
    }

    private fun load() {
        viewModelScope.launch {
            catalogue = gameRepository.getGames().firstSuccessOrErrorData().orEmpty()
            settingsRepository.getSettings().collect { result ->
                val settings = result.data ?: return@collect
                _state.update { current -> current.applySettings(settings) }
                refreshChannels()
            }
        }
    }

    private fun update(transform: (NotificationSettings) -> NotificationSettings) {
        viewModelScope.launch {
            settingsMutex.withLock {
                val stored = settingsRepository.getSettings().firstSuccessOrErrorData()
                    ?: return@withLock
                settingsRepository.updateSettings(transform(stored)).firstSuccessOrErrorData()
            }
        }
    }

    private fun NotificationSettingsState.applySettings(
        settings: NotificationSettings,
    ): NotificationSettingsState = copy(
        isLoading = false,
        pushEnabled = settings.pushEnabled,
        watchedGames = catalogue
            .filter { it.id in settings.watchedGameIds }
            .map { WatchedGameUi(id = it.id, name = it.name) },
        pickableGames = catalogue
            .filterNot { it.id in settings.watchedGameIds }
            .map { WatchedGameUi(id = it.id, name = it.name) },
    )
}
