package ru.gohasoft.wanderingtable.feature.main.support

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import ru.gohasoft.wanderingtable.core.domain.repository.SupportRepository
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Back
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.ShowSnackbar
import ru.gohasoft.wanderingtable.feature.main.fake.FakeRouter
import ru.gohasoft.wanderingtable.feature.main.screen.support.SupportEffect
import ru.gohasoft.wanderingtable.feature.main.screen.support.SupportEvent
import ru.gohasoft.wanderingtable.feature.main.screen.support.SupportState
import ru.gohasoft.wanderingtable.feature.main.screen.support.SupportViewModel

@OptIn(ExperimentalCoroutinesApi::class)
class SupportViewModelTest {
    private val router = FakeRouter()
    private val request = SupportEvent.OnLoad("ru", dark = false)
    private val requests = mutableListOf<SupportEvent.OnLoad>()
    private var response: Result<ByteArray> = Result.Error(NetworkException.NoInternet())
    private val repository = object : SupportRepository {
        override fun getDocument(language: String, dark: Boolean) = flowOf(response).also {
            requests += SupportEvent.OnLoad(language, dark)
        }
    }

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `one tap opens the dialer once with the displayed club number`() = runTest {
        val vm = SupportViewModel(router, repository)
        response = Result.Success(File(System.getProperty("support.testDocument")).readBytes())
        vm.state.test {
            assertThat(awaitItem()).isEqualTo(SupportState.Loading)
            vm.onEvent(request)
            assertThat(awaitItem()).isInstanceOf(SupportState.Ready::class)
        }
        vm.effects.test {
            expectNoEvents()
            vm.onEvent(SupportEvent.OnCallClick("+12025550142"))
            assertThat(awaitItem()).isEqualTo(SupportEffect.OpenDialer("+12025550142"))
            vm.onEvent(SupportEvent.OnCallClick("*123#"))
            assertThat(vm.state.value).isInstanceOf(SupportState.Error::class)
            expectNoEvents()
        }
    }

    @Test
    fun `unavailable dialer shows feedback and the user can still go back`() {
        val vm = SupportViewModel(router, repository)
        vm.onEvent(SupportEvent.OnDialerUnavailable("+12025550142"))
        assertThat(router.executedCommands.single()).isInstanceOf(ShowSnackbar::class)
        vm.onEvent(SupportEvent.OnBackClick)
        assertThat(router.executedCommands.last()).isInstanceOf(Back::class)
    }

    @Test
    fun `retry reloads a failed page and rejects malformed bytes`() = runTest {
        val vm = SupportViewModel(router, repository)
        vm.onEvent(request)
        vm.onEvent(request)
        assertThat(requests).isEqualTo(listOf(request))
        vm.state.test {
            assertThat(awaitItem()).isInstanceOf(SupportState.Error::class)
            response = Result.Success(byteArrayOf(1, 2, 3))
            vm.onEvent(SupportEvent.OnRetryClick)
            assertThat(awaitItem()).isEqualTo(SupportState.Loading)
            assertThat(awaitItem()).isInstanceOf(SupportState.Error::class)
        }
        response = Result.Error(NetworkException.NoInternet())
        val other = SupportEvent.OnLoad("en", dark = true)
        vm.onEvent(other)
        assertThat(requests).isEqualTo(listOf(request, request, other))
    }
}
