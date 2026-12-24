package ru.gohasoft.wanderingtable.feature.main.support

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isNull
import assertk.assertions.isNotNull
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.exception.NetworkException
import ru.gohasoft.wanderingtable.core.domain.model.remoteui.RemoteUiVariant
import ru.gohasoft.wanderingtable.core.domain.repository.RemoteUiRepository
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Back
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.ShowSnackbar
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteDocument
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
    private val document = File(requireNotNull(System.getProperty("support.testDocument"))).readBytes()
    private val repository = object : RemoteUiRepository {
        override fun <T : Any> getDocument(variant: RemoteUiVariant, decode: (ByteArray) -> T?): Flow<Result<T>> = flow {
            assertThat(variant.id).isEqualTo("support")
            requests += SupportEvent.OnLoad(variant.language, variant.dark)
            val result = response
            val value = result.data?.let(decode)
            emit(when (result) {
                is Result.Loading -> Result.Loading(value)
                is Result.Error -> Result.Error(result.error, value)
                is Result.Success -> Result.Success(value)
            })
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
        response = Result.Success(document)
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
    fun `rejects oversized truncated and newer documents`() {
        assertThat(RemoteDocument.decode(document)).isNotNull()
        assertThat(RemoteDocument.decode(document.copyOf(40))).isNull()
        assertThat(RemoteDocument.decode(ByteArray(RemoteUiVariant.MAX_BYTES + 1))).isNull()
        // alpha26 Header: the first operation stores the major version in the low 16 bits.
        val newer = document.copyOf().also { it[4] = 2 }
        assertThat(RemoteDocument.decode(newer)).isNull()
    }

    @Test
    fun `cached page survives failed refresh retry and variant changes`() = runTest {
        val vm = SupportViewModel(router, repository)
        response = Result.Error(NetworkException.NoInternet(), document)
        vm.onEvent(request)
        assertThat((vm.state.value as SupportState.Ready).refreshFailed).isEqualTo(true)
        response = Result.Success(document)
        vm.onEvent(SupportEvent.OnRetryClick)
        assertThat((vm.state.value as SupportState.Ready).refreshFailed).isEqualTo(false)
        val dark = request.copy(dark = true)
        val english = dark.copy(language = "en-GB")
        vm.onEvent(dark)
        vm.onEvent(dark)
        response = Result.Error(NetworkException.NoInternet())
        vm.onEvent(english)
        assertThat(vm.state.value).isInstanceOf(SupportState.Error::class)
        assertThat(requests).isEqualTo(listOf(request, request, dark, english))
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
