package ru.gohasoft.wanderingtable.feature.main.screen.accountsettings

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.exception.AppException
import ru.gohasoft.wanderingtable.core.domain.exception.LocalException
import ru.gohasoft.wanderingtable.core.domain.exception.NetworkException
import ru.gohasoft.wanderingtable.core.domain.firstSuccessOrErrorResult
import ru.gohasoft.wanderingtable.core.domain.orUnknownErrorResult
import ru.gohasoft.wanderingtable.core.domain.repository.AuthRepository
import ru.gohasoft.wanderingtable.core.domain.repository.UserRepository
import ru.gohasoft.wanderingtable.core.presentation.navigation.AppEntryScreens
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Back
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.NewRoot
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.ShowSnackbar
import ru.gohasoft.wanderingtable.core.presentation.navigation.router.Router
import ru.gohasoft.wanderingtable.core.presentation.utils.SnackbarScreenConfig
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource.StringResource
import ru.gohasoft.wanderingtable.core.presentation.viewmodel.MviViewModel
import ru.gohasoft.wanderingtable.feature.main.R
import ru.gohasoft.wanderingtable.feature.main.mapper.toInitials
import ru.gohasoft.wanderingtable.feature.main.mapper.toLoadError
import ru.gohasoft.wanderingtable.feature.main.screen.accountsettings.AccountOperation.CHANGE_PASSWORD
import ru.gohasoft.wanderingtable.feature.main.screen.accountsettings.AccountOperation.DELETE_ACCOUNT
import ru.gohasoft.wanderingtable.feature.main.screen.accountsettings.AccountOperation.UPLOAD_AVATAR

@HiltViewModel
internal class AccountSettingsViewModel @Inject constructor(
    private val router: Router,
    private val appEntryScreens: AppEntryScreens,
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
) : MviViewModel<AccountSettingsState, AccountSettingsEvent, Unit>() {

    // Passwords and confirmation of an irreversible action must never go into saved state.
    private val _state = MutableStateFlow(AccountSettingsState())
    override val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            // The profile tab already refreshes this Room row. Uploads update the same row.
            userRepository.getProfile(refresh = false).collect { result ->
                val user = result.data?.user ?: return@collect
                _state.update {
                    it.copy(name = user.name, initials = user.name.toInitials(), avatarUrl = user.avatarUrl)
                }
            }
        }
    }

    override fun onEvent(event: AccountSettingsEvent) {
        if (state.value.isBusy) return
        when (event) {
            AccountSettingsEvent.OnBackClick -> router.execute(Back())
            is AccountSettingsEvent.OnPhotoPicked ->
                submit(UPLOAD_AVATAR, userRepository.updateAvatar(event.uri))
            is AccountSettingsEvent.OnCurrentPasswordChanged -> _state.update {
                it.copy(currentPassword = event.value, currentPasswordError = null, newPasswordError = null)
            }
            is AccountSettingsEvent.OnNewPasswordChanged -> _state.update {
                it.copy(newPassword = event.value, newPasswordError = null, confirmationError = null)
            }
            is AccountSettingsEvent.OnConfirmationChanged -> _state.update {
                it.copy(confirmation = event.value, confirmationError = null)
            }
            AccountSettingsEvent.OnChangePasswordClick -> changePassword()
            AccountSettingsEvent.OnDeleteClick -> _state.update { it.copy(confirmDeletion = true) }
            AccountSettingsEvent.OnDeleteDismissed -> _state.update { it.copy(confirmDeletion = false) }
            AccountSettingsEvent.OnDeleteConfirmed -> if (state.value.confirmDeletion) {
                submit(DELETE_ACCOUNT, authRepository.deleteAccount())
            }
        }
    }

    private fun changePassword() {
        val form = state.value
        val currentError = if (form.currentPassword.isBlank()) {
            StringResource(R.string.account_password_required)
        } else null
        val newError = when {
            !passwordPattern.matches(form.newPassword) -> StringResource(R.string.account_password_rules)
            form.newPassword.encodeToByteArray().size > 72 -> StringResource(R.string.account_password_too_long)
            form.newPassword == form.currentPassword -> StringResource(R.string.account_password_same)
            else -> null
        }
        val mismatch = if (form.newPassword != form.confirmation) {
            StringResource(R.string.account_password_mismatch)
        } else null
        if (currentError != null || newError != null || mismatch != null) {
            _state.update {
                it.copy(currentPasswordError = currentError, newPasswordError = newError, confirmationError = mismatch)
            }
            return
        }
        submit(CHANGE_PASSWORD, authRepository.changePassword(form.currentPassword, form.newPassword))
    }

    private fun submit(operation: AccountOperation, request: Flow<Result<Unit>>) {
        _state.update { it.copy(pending = operation, confirmDeletion = false) }
        viewModelScope.launch {
            val result = request.firstSuccessOrErrorResult().orUnknownErrorResult()
            if (result is Result.Error) {
                _state.update { it.copy(pending = null) }
                showError(operation, result.error)
                return@launch
            }
            when (operation) {
                UPLOAD_AVATAR -> {
                    _state.update { it.copy(pending = null) }
                    router.execute(snackbar(StringResource(R.string.account_avatar_updated)))
                }
                CHANGE_PASSWORD -> exitAccount(StringResource(R.string.account_password_updated))
                DELETE_ACCOUNT -> exitAccount(StringResource(R.string.account_deleted))
            }
        }
    }

    private fun showError(operation: AccountOperation, error: AppException) {
        when {
            error is NetworkException.Unauthorized -> exitAccount(error.toLoadError())
            operation == CHANGE_PASSWORD && error is NetworkException.Forbidden -> _state.update {
                it.copy(currentPasswordError = StringResource(R.string.account_password_wrong))
            }
            operation == DELETE_ACCOUNT && error is NetworkException.Conflict ->
                router.execute(snackbar(StringResource(R.string.account_delete_manager)))
            operation == UPLOAD_AVATAR && (error is LocalException ||
                error is NetworkException.PayloadTooLarge || error is NetworkException.BadRequest) ->
                router.execute(snackbar(StringResource(R.string.account_avatar_error)))
            else -> router.execute(snackbar(error.toLoadError()))
        }
    }

    private fun exitAccount(message: TextResource) {
        _state.update { it.copy(currentPassword = "", newPassword = "", confirmation = "") }
        router.execute(NewRoot(appEntryScreens.login()), snackbar(message))
    }

    private fun snackbar(text: TextResource) = ShowSnackbar(SnackbarScreenConfig { message(text) })

    private companion object {
        val passwordPattern = Regex("^(?=.*[a-z])(?=.*[A-Z])(?=.*[0-9]).{8,}$")
    }
}
