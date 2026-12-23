package ru.gohasoft.wanderingtable.feature.main.profile

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.exception.NetworkException
import ru.gohasoft.wanderingtable.core.domain.model.user.Role
import ru.gohasoft.wanderingtable.core.domain.model.user.UserProfile
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.ShowSnackbar
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Forward
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.NewRoot
import ru.gohasoft.wanderingtable.feature.main.fake.FakeAppEntryScreens
import ru.gohasoft.wanderingtable.feature.main.fake.FakeAuthRepository
import ru.gohasoft.wanderingtable.feature.main.fake.FakeDeviceRepository
import ru.gohasoft.wanderingtable.feature.main.fake.FakePushTokenProvider
import ru.gohasoft.wanderingtable.feature.main.fake.FakeRouter
import ru.gohasoft.wanderingtable.feature.main.fake.FakeUserRepository
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.profile.ProfileEvent
import ru.gohasoft.wanderingtable.feature.main.screen.shell.content.profile.ProfileViewModel

class ProfileViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var router: FakeRouter
    private lateinit var authRepository: FakeAuthRepository
    private lateinit var userRepository: FakeUserRepository
    private lateinit var deviceRepository: FakeDeviceRepository

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        router = FakeRouter()
        authRepository = FakeAuthRepository()
        userRepository = FakeUserRepository()
        deviceRepository = FakeDeviceRepository()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `profile shows the saved photo and opens account settings`() = runTest {
        val profile = FakeUserRepository.profile()
        userRepository.profile = profile.copy(user = profile.user.copy(avatarUrl = "photo"))
        val vm = createViewModel()
        assertThat(vm.state.value.profile?.avatarUrl).isEqualTo("photo")
        vm.onEvent(ProfileEvent.OnAccountSettingsClick)
        assertThat(router.executedCommands.single()).isInstanceOf(Forward::class)
    }

    @Test
    fun `game history is available to an ordinary player`() = runTest {
        val vm = createViewModel()
        assertThat(vm.state.value.profile?.userId).isEqualTo("me")
        vm.onEvent(ProfileEvent.OnGameHistoryClick)
        assertThat(router.executedCommands.single()).isInstanceOf(Forward::class)
    }

    @Test
    fun `support is available to a regular club member`() = runTest {
        val vm = createViewModel()
        vm.onEvent(ProfileEvent.OnSupportClick)
        assertThat(router.executedCommands.single()).isInstanceOf(Forward::class)
    }

    @Test
    fun `about the app opens for a regular club member`() = runTest {
        val vm = createViewModel()
        vm.onEvent(ProfileEvent.OnAboutAppClick)
        assertThat(router.executedCommands.single()).isInstanceOf(Forward::class)
    }

    @Test
    fun `the profile loads into the header`() = runTest {
        val viewModel = createViewModel()

        val profile = viewModel.state.value.profile
        assertThat(profile).isNotNull()
        assertThat(profile?.initials).isEqualTo("AN")
        assertThat(profile?.wins).isEqualTo("19")
    }

    @Test
    fun `returning to profile shows a game finished on another device`() = runTest {
        val vm = createViewModel()
        vm.onEvent(ProfileEvent.OnResume)
        assertThat(userRepository.profileRequests).isEqualTo(1)
        userRepository.profile = FakeUserRepository.profile(wins = 20, gamesPlayed = 43)
        vm.onEvent(ProfileEvent.OnResume)
        assertThat(vm.state.value.profile?.gamesPlayed).isEqualTo("43")
        assertThat(vm.state.value.profile?.wins).isEqualTo("20")
        assertThat(userRepository.profileRequests).isEqualTo(2)
    }

    @Test
    fun `pull refresh keeps the header and ignores repeated pulls until new stats arrive`() = runTest {
        val vm = createViewModel()
        val results = MutableStateFlow<Result<UserProfile>>(Result.Loading(userRepository.profile))
        userRepository.profileFlow = results
        vm.onEvent(ProfileEvent.OnRefresh)
        vm.onEvent(ProfileEvent.OnRefresh)
        assertThat(userRepository.profileRequests).isEqualTo(2)
        assertThat(vm.state.value.isRefreshing).isEqualTo(true)
        assertThat(vm.state.value.isLoading).isEqualTo(false)
        assertThat(vm.state.value.profile?.wins).isEqualTo("19")
        results.value = Result.Success(FakeUserRepository.profile(wins = 20))
        assertThat(vm.state.value.isRefreshing).isEqualTo(false)
        assertThat(vm.state.value.profile?.wins).isEqualTo("20")
    }

    @Test
    fun `pull during opening reuses the request and a network error keeps cached stats`() = runTest {
        val results = MutableStateFlow<Result<UserProfile>>(Result.Loading(userRepository.profile))
        userRepository.profileFlow = results
        val vm = createViewModel()
        vm.onEvent(ProfileEvent.OnResume)
        vm.onEvent(ProfileEvent.OnRefresh)
        assertThat(userRepository.profileRequests).isEqualTo(1)
        results.value = Result.Error(NetworkException.NoInternet(), userRepository.profile)
        assertThat(vm.state.value.isRefreshing).isEqualTo(false)
        assertThat(vm.state.value.profile?.wins).isEqualTo("19")
        assertThat(router.executedCommands.single()).isInstanceOf(ShowSnackbar::class)
    }

    @Test
    fun `logging out unbinds this device before clearing the session`() = runTest {
        val viewModel = createViewModel()

        viewModel.onEvent(ProfileEvent.OnLogOutClick)

        assertThat(deviceRepository.unregisteredTokens).containsExactly("fcm-token")
        assertThat(authRepository.logOutCallCount).isEqualTo(1)
        assertThat(router.executedCommands.last()).isInstanceOf(NewRoot::class)
    }

    @Test
    fun `a build without messaging still logs out`() = runTest {
        val viewModel = createViewModel(pushToken = null)

        viewModel.onEvent(ProfileEvent.OnLogOutClick)

        assertThat(deviceRepository.unregisteredTokens).isEmpty()
        assertThat(authRepository.logOutCallCount).isEqualTo(1)
        assertThat(router.executedCommands.last()).isInstanceOf(NewRoot::class)
    }

    @Test
    fun `a second tap on log out does not sign out twice`() = runTest {
        val viewModel = createViewModel()

        viewModel.onEvent(ProfileEvent.OnLogOutClick)
        viewModel.onEvent(ProfileEvent.OnLogOutClick)

        assertThat(authRepository.logOutCallCount).isEqualTo(1)
    }

    /** The row is the only way into role management, so its flag must follow the actual role. */
    @Test
    fun `club administration is offered only to a club manager`() = runTest {
        assertThat(createViewModel().state.value.profile?.isClubManager).isEqualTo(false)

        userRepository.profile = FakeUserRepository.profile(roles = listOf(Role.CLUB_MANAGER))

        assertThat(createViewModel().state.value.profile?.isClubManager).isEqualTo(true)
    }

    @Test
    fun `club administration navigates`() = runTest {
        val viewModel = createViewModel()

        viewModel.onEvent(ProfileEvent.OnClubAdminClick)

        assertThat(router.executedCommands.last()).isInstanceOf(Forward::class)
    }

    @Test
    fun `notification settings is a real destination`() = runTest {
        val viewModel = createViewModel()

        viewModel.onEvent(ProfileEvent.OnNotificationSettingsClick)

        assertThat(router.executedCommands.last()).isInstanceOf(Forward::class)
    }

    @Test
    fun `a failed profile read with nothing cached shows an error`() = runTest {
        userRepository.getProfileResult = Result.Error(NetworkException.NoInternet())

        val viewModel = createViewModel()

        assertThat(viewModel.state.value.error).isNotNull()
    }

    /** Being offline with a stored profile shows the stored one rather than an error screen. */
    @Test
    fun `a failed refresh keeps the cached profile on screen`() = runTest {
        userRepository.getProfileResult = Result.Error(
            error = NetworkException.NoInternet(),
            data = FakeUserRepository.profile(name = "Alex Novak"),
        )

        val viewModel = createViewModel()

        assertThat(viewModel.state.value.error).isNull()
        assertThat(viewModel.state.value.profile?.initials).isEqualTo("AN")
    }


    private fun createViewModel(pushToken: String? = "fcm-token") = ProfileViewModel(
        router = router,
        appEntryScreens = FakeAppEntryScreens(),
        authRepository = authRepository,
        userRepository = userRepository,
        deviceRepository = deviceRepository,
        pushTokenProvider = FakePushTokenProvider(pushToken),
    )
}
