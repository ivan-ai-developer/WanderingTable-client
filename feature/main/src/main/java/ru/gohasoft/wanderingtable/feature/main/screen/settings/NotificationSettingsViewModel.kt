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
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Back
import ru.gohasoft.wanderingtable.core.presentation.navigation.router.Router
import ru.gohasoft.wanderingtable.core.presentation.viewmodel.MviViewModel
import ru.gohasoft.wanderingtable.domain.game.model.catalog.Game
import ru.gohasoft.wanderingtable.domain.game.repository.catalog.GameRepository
import ru.gohasoft.wanderingtable.domain.notification.model.NotificationSettings
import ru.gohasoft.wanderingtable.domain.notification.push.NotificationChannelProvider
import ru.gohasoft.wanderingtable.domain.notification.push.NotificationChannelSettings
import ru.gohasoft.wanderingtable.domain.notification.push.NotificationChannelStatus
import ru.gohasoft.wanderingtable.domain.notification.repository.NotificationSettingsRepository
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
    private var pendingGame: Game? = null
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
                if (event.enabled) {
                    emitEffect(NotificationSettingsEffect.CheckPermissionHistory)
                } else {
                    _state.update { it.copy(isPermissionSettingsDialogVisible = true) }
                }
            }

            is OnPermissionHistoryReceived -> {
                if (event.wasDenied) {
                    _state.update { it.copy(isPermissionSettingsDialogVisible = true) }
                } else {
                    emitEffect(NotificationSettingsEffect.RequestPermission)
                }
            }

            is OnPermissionResult, is OnAppSettingsReturned -> refreshChannels()
            NotificationSettingsEvent.OnChannelSettingsReturned -> {
                val game = pendingGame
                pendingGame = null
                refreshChannels()
                if (game != null && gameChannel(game).enabled) watch(game.id)
            }
            OnSystemSettingsChanged -> refreshChannels()
            is OnGameInvitesChanged -> requestChannelChange(channels.opponents, event.enabled)
            is OnClubNewsChanged -> requestChannelChange(channels.clubNews, event.enabled)
            is OnGameRemindersChanged -> requestChannelChange(channels.gameReminders, event.enabled)
            is OnWatchedGameChanged -> channels.games[event.gameId]?.let {
                requestChannelChange(it, event.enabled)
            }

            OnChannelSettingsDismissed -> {
                pendingGame = null
                _state.update { it.copy(channelSettingsDialog = null) }
            }
            OnChannelSettingsConfirmed -> {
                val channel = _state.value.channelSettingsDialog?.channel ?: return
                _state.update { it.copy(channelSettingsDialog = null) }
                emitEffect(NotificationSettingsEffect.OpenChannelSettings(channel.id))
            }

            OnAddGameClick -> _state.update { it.copy(isGamePickerVisible = true) }
            OnGamePickerDismissed -> _state.update { it.copy(isGamePickerVisible = false) }
            is OnGamePicked -> {
                _state.update { it.copy(isGamePickerVisible = false) }
                val game = catalogue.find { it.id == event.gameId } ?: return
                val channel = gameChannel(game)
                if (channel.enabled) {
                    watch(game.id)
                } else {
                    pendingGame = game
                    requestChannelChange(channel, true)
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

    private fun gameChannel(game: Game) =
        channelProvider.getSettings(mapOf(game.id to game.name)).games.getValue(game.id)

    private fun watch(id: String) {
        update { it.copy(watchedGameIds = it.watchedGameIds + id) }
    }

    private fun requestChannelChange(channel: NotificationChannelStatus, enable: Boolean) {
        if (!channels.notificationsEnabled) {
            pendingGame = null
            _state.update { it.copy(isPermissionSettingsDialogVisible = true) }
            return
        }
        _state.update { it.copy(channelSettingsDialog = ChannelSettingsDialogUi(channel, enable)) }
    }

    private fun refreshChannels() {
        channels = channelProvider.getSettings(_state.value.watchedGames.associate { it.id to it.name })
        _state.update {
            it.copy(
                canPostNotifications = channels.notificationsEnabled,
                gameInvites = channels.notificationsEnabled && channels.opponents.enabled,
                clubNews = channels.notificationsEnabled && channels.clubNews.enabled,
                gameReminders = channels.notificationsEnabled && channels.gameReminders.enabled,
            )
        }
        val blocked = channels.games.filterValues { !it.enabled }.keys
        if (blocked.isNotEmpty()) {
            update { settings ->
                settings.copy(
                    watchedGameIds = settings.watchedGameIds - blocked,
                    mutedGameIds = settings.mutedGameIds - blocked,
                )
            }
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
        watchedGames = catalogue
            .filter { it.id in settings.watchedGameIds }
            .map { WatchedGameUi(id = it.id, name = it.name) },
        pickableGames = catalogue
            .filterNot { it.id in settings.watchedGameIds }
            .map { WatchedGameUi(id = it.id, name = it.name) },
    )
}
