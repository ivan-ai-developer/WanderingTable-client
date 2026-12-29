package ru.gohasoft.wanderingtable.feature.main.screen.shell.content.profile

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.firstSuccessOrErrorResult
import ru.gohasoft.wanderingtable.domain.notification.push.PushTokenProvider
import ru.gohasoft.wanderingtable.domain.auth.repository.AuthRepository
import ru.gohasoft.wanderingtable.domain.notification.repository.DeviceRepository
import ru.gohasoft.wanderingtable.domain.user.repository.UserRepository
import ru.gohasoft.wanderingtable.core.presentation.navigation.AppEntryScreens
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Forward
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.NewRoot
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.ShowSnackbar
import ru.gohasoft.wanderingtable.core.presentation.navigation.router.Router
import ru.gohasoft.wanderingtable.core.presentation.utils.SnackbarScreenConfig
import ru.gohasoft.wanderingtable.core.presentation.viewmodel.MviViewModel
import ru.gohasoft.wanderingtable.feature.main.mapper.toLoadError
import ru.gohasoft.wanderingtable.feature.main.mapper.toProfileUi
import ru.gohasoft.wanderingtable.feature.main.screen.about.AboutAppScreen
import ru.gohasoft.wanderingtable.feature.main.screen.accountsettings.AccountSettingsScreen
import ru.gohasoft.wanderingtable.feature.main.screen.gamehistory.GameHistoryScreen
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.profile.ProfileEvent.OnClubAdminClick
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.profile.ProfileEvent.OnLogOutClick
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.profile.ProfileEvent.OnNotificationSettingsClick
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.profile.ProfileEvent.OnRetryClick
import ru.gohasoft.wanderingtable.feature.main.screen.clubadmin.ClubAdminScreen
import ru.gohasoft.wanderingtable.feature.main.screen.settings.NotificationSettingsScreen
import ru.gohasoft.wanderingtable.feature.main.screen.support.SupportScreen

@HiltViewModel
internal class ProfileViewModel @Inject constructor(
    private val router: Router,
    private val appEntryScreens: AppEntryScreens,
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val deviceRepository: DeviceRepository,
    private val pushTokenProvider: PushTokenProvider,
) : MviViewModel<ProfileState, ProfileEvent, Unit>() {

    private val _state = MutableStateFlow(ProfileState())
    override val state: StateFlow<ProfileState> = _state.asStateFlow()

    /** The offline-first read never completes, so a retry replaces the collection rather than
     *  stacking a second one on top of it. */
    private var loadJob: Job? = null
    private var hasResumed = false
    private var fetchPending = false

    init {
        load()
    }

    override fun onEvent(event: ProfileEvent) {
        when (event) {
            ProfileEvent.OnResume -> {
                // The tab shares its ViewModel across visits. Another player may have finished a game.
                if (hasResumed) load()
                hasResumed = true
            }
            ProfileEvent.OnRefresh -> load(manual = true)
            ProfileEvent.OnGameHistoryClick -> if (!state.value.isLoggingOut) {
                val profile = state.value.profile ?: return
                router.execute(Forward(GameHistoryScreen(profile.userId)))
            }
            ProfileEvent.OnAccountSettingsClick -> if (!state.value.isLoggingOut) {
                router.execute(Forward(AccountSettingsScreen))
            }
            OnNotificationSettingsClick -> router.execute(Forward(NotificationSettingsScreen))
            ProfileEvent.OnSupportClick -> if (!state.value.isLoggingOut) {
                router.execute(Forward(SupportScreen))
            }
            ProfileEvent.OnAboutAppClick -> if (!state.value.isLoggingOut) {
                router.execute(Forward(AboutAppScreen))
            }
            OnClubAdminClick -> router.execute(Forward(ClubAdminScreen))
            OnLogOutClick -> logOut()
            OnRetryClick -> load()
        }
    }

    /**
     * The profile is offline-first: the cached copy paints immediately and the refresh replaces it
     * when it lands. Only an empty cache with a failed refresh is an error state — being offline
     * with a stored profile shows the stored one, stale statistics and all.
     */
    private fun load(manual: Boolean = false) {
        if (state.value.isLoggingOut) return
        if (fetchPending) {
            // A pull during the opening request can use the same response.
            if (manual) _state.update { it.copy(isRefreshing = true) }
            return
        }
        loadJob?.cancel()
        fetchPending = true
        _state.update { it.copy(isLoading = it.profile == null, isRefreshing = manual, error = null) }
        loadJob = viewModelScope.launch {
            userRepository.getProfile().collect { result ->
                fetchPending = result is Result.Loading
                val error = (result as? Result.Error)?.error?.toLoadError()
                val notifyFailure = state.value.isRefreshing && !state.value.isLoggingOut
                _state.update { current ->
                    val profile = result.data?.toProfileUi()
                        ?: current.profile.takeUnless { result is Result.Success }
                    current.copy(
                        profile = profile,
                        isLoading = fetchPending && profile == null,
                        isRefreshing = current.isRefreshing && fetchPending,
                        error = if (profile == null) error else null,
                    )
                }
                if (notifyFailure && error != null && state.value.profile != null) {
                    router.execute(ShowSnackbar(SnackbarScreenConfig { message(error) }))
                }
            }
        }
    }

    /**
     * Unbinding the push token first, so a signed-out phone stops receiving this account's
     * notifications. It is best effort: a failed unbind must not keep the user signed in, and the
     * session is cleared locally whatever the server answers.
     */
    private fun logOut() {
        if (_state.value.isLoggingOut) return
        _state.update { it.copy(isLoggingOut = true) }
        viewModelScope.launch {
            pushTokenProvider.currentToken()?.let { token ->
                deviceRepository.unregisterPushToken(token).firstSuccessOrErrorResult()
            }
            // Stop observing before the session goes: logging out empties the cache the profile
            // flow reads, and a last emission of nothing would blank the screen on the way out.
            loadJob?.cancel()
            authRepository.logOut().firstSuccessOrErrorResult()
            router.execute(NewRoot(appEntryScreens.login()))
        }
    }
}
