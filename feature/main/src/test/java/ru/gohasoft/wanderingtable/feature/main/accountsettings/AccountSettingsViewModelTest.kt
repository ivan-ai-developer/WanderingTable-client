package ru.gohasoft.wanderingtable.feature.main.accountsettings

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.exception.NetworkException
import ru.gohasoft.wanderingtable.core.domain.model.user.UserProfile
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.NewRoot
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.ShowSnackbar
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource.StringResource
import ru.gohasoft.wanderingtable.feature.main.R
import ru.gohasoft.wanderingtable.feature.main.fake.FakeAppEntryScreens
import ru.gohasoft.wanderingtable.feature.main.fake.FakeAuthRepository
import ru.gohasoft.wanderingtable.feature.main.fake.FakeRouter
import ru.gohasoft.wanderingtable.feature.main.fake.FakeUserRepository
import ru.gohasoft.wanderingtable.feature.main.screen.accountsettings.AccountSettingsEvent
import ru.gohasoft.wanderingtable.feature.main.screen.accountsettings.AccountSettingsViewModel

class AccountSettingsViewModelTest {
    private val router = FakeRouter()
    private val auth = FakeAuthRepository()
    private val users = FakeUserRepository()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = AccountSettingsViewModel(router, FakeAppEntryScreens(), auth, users)

    @Test
    fun `photo follows cached profile and failed uploads preserve the last photo and password draft`() = runTest {
        val profile = FakeUserRepository.profile()
        val updates = MutableStateFlow<Result<UserProfile>>(Result.Loading(profile))
        users.profileFlow = updates
        val vm = viewModel()
        assertThat(vm.state.value.initials).isEqualTo("AN")
        vm.onEvent(AccountSettingsEvent.OnCurrentPasswordChanged("my draft"))
        vm.onEvent(AccountSettingsEvent.OnPhotoPicked("content://pictures/1"))
        updates.value = Result.Success(profile.copy(user = profile.user.copy(avatarUrl = "photo")))
        assertThat(vm.state.value.avatarUrl).isEqualTo("photo")
        users.avatarResult = Result.Error(NetworkException.NoInternet())
        vm.onEvent(AccountSettingsEvent.OnPhotoPicked("content://pictures/2"))
        assertThat(users.avatarUploads).containsExactly("content://pictures/1", "content://pictures/2")
        assertThat(vm.state.value.avatarUrl).isEqualTo("photo")
        assertThat(vm.state.value.currentPassword).isEqualTo("my draft")
        assertThat(vm.state.value.isBusy).isFalse()
        assertThat(router.executedCommands.last()).isInstanceOf(ShowSnackbar::class)
    }

    @Test
    fun `validation rejects blank current password weak unchanged and mismatched new passwords`() = runTest {
        val vm = viewModel()
        vm.onEvent(AccountSettingsEvent.OnChangePasswordClick)
        assertThat(vm.state.value.currentPasswordError).isNotNull()
        vm.onEvent(AccountSettingsEvent.OnCurrentPasswordChanged("Password1"))
        for (invalid in listOf("Password1", "short", "alllowercase2", "NoDigits", "A2" + "a".repeat(71))) {
            vm.onEvent(AccountSettingsEvent.OnNewPasswordChanged(invalid))
            vm.onEvent(AccountSettingsEvent.OnConfirmationChanged(invalid))
            vm.onEvent(AccountSettingsEvent.OnChangePasswordClick)
            assertThat(vm.state.value.newPasswordError).isNotNull()
        }
        vm.onEvent(AccountSettingsEvent.OnNewPasswordChanged("Updated2"))
        vm.onEvent(AccountSettingsEvent.OnChangePasswordClick)
        assertThat(vm.state.value.confirmationError).isNotNull()
        assertThat(auth.passwordChanges).isEmpty()
        assertThat(router.executedCommands).isEmpty()
    }

    @Test
    fun `wrong current password permits retry and success clears the form and replaces the stack`() = runTest {
        val vm = viewModel()
        auth.passwordResult = Result.Error(NetworkException.Forbidden())
        vm.onEvent(AccountSettingsEvent.OnCurrentPasswordChanged("Wrong123"))
        vm.onEvent(AccountSettingsEvent.OnNewPasswordChanged("Updated2"))
        vm.onEvent(AccountSettingsEvent.OnConfirmationChanged("Updated2"))
        vm.onEvent(AccountSettingsEvent.OnChangePasswordClick)
        assertThat(vm.state.value.currentPasswordError).isEqualTo(StringResource(R.string.account_password_wrong))
        assertThat(router.executedCommands).isEmpty()

        auth.passwordResult = Result.Success(Unit)
        vm.onEvent(AccountSettingsEvent.OnCurrentPasswordChanged("Password1"))
        assertThat(vm.state.value.currentPasswordError).isNull()
        vm.onEvent(AccountSettingsEvent.OnChangePasswordClick)
        assertThat(auth.passwordChanges.last()).isEqualTo("Password1" to "Updated2")
        assertThat(vm.state.value.currentPassword).isEmpty()
        assertThat(vm.state.value.newPassword).isEmpty()
        assertThat(vm.state.value.confirmation).isEmpty()
        assertThat(router.executedCommands.first()).isInstanceOf(NewRoot::class)
    }

    @Test
    fun `delete requires an open dialog and a second confirmation cannot repeat it`() = runTest {
        val deletion = MutableStateFlow<Result<Unit>>(Result.Loading())
        auth.deletion = deletion
        val vm = viewModel()
        vm.state.test {
            assertThat(awaitItem().confirmDeletion).isFalse()
            vm.onEvent(AccountSettingsEvent.OnDeleteClick)
            assertThat(awaitItem().confirmDeletion).isTrue()
            vm.onEvent(AccountSettingsEvent.OnDeleteDismissed)
            assertThat(awaitItem().confirmDeletion).isFalse()
            vm.onEvent(AccountSettingsEvent.OnDeleteConfirmed)
            assertThat(auth.deleteCalls).isEqualTo(0)
            vm.onEvent(AccountSettingsEvent.OnDeleteClick)
            assertThat(awaitItem().confirmDeletion).isTrue()
            vm.onEvent(AccountSettingsEvent.OnDeleteConfirmed)
            assertThat(awaitItem().isBusy).isTrue()
            vm.onEvent(AccountSettingsEvent.OnDeleteConfirmed)
            vm.onEvent(AccountSettingsEvent.OnBackClick)
            assertThat(auth.deleteCalls).isEqualTo(1)
            assertThat(router.executedCommands).isEmpty()
            deletion.value = Result.Success(Unit)
            assertThat(router.executedCommands.first()).isInstanceOf(NewRoot::class)
        }
    }

    @Test
    fun `failed deletion keeps the account open and requires fresh confirmation`() = runTest {
        auth.deletion = flowOf(Result.Error(NetworkException.Conflict()))
        val vm = viewModel()
        vm.onEvent(AccountSettingsEvent.OnDeleteClick)
        vm.onEvent(AccountSettingsEvent.OnDeleteConfirmed)
        vm.onEvent(AccountSettingsEvent.OnDeleteConfirmed)
        assertThat(auth.deleteCalls).isEqualTo(1)
        assertThat(vm.state.value.isBusy).isFalse()
        assertThat(vm.state.value.confirmDeletion).isFalse()
        assertThat(router.executedCommands.single()).isInstanceOf(ShowSnackbar::class)
    }
}
