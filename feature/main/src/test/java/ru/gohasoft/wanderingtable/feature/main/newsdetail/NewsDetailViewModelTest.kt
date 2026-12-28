package ru.gohasoft.wanderingtable.feature.main.newsdetail

import ru.gohasoft.wanderingtable.core.domain.model.remoteui.RemoteUiVariant
import ru.gohasoft.wanderingtable.core.domain.repository.RemoteUiRepository

import assertk.assertThat
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isNull
import assertk.assertions.isNotNull
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.model.Session
import ru.gohasoft.wanderingtable.core.domain.model.news.NewsItem
import ru.gohasoft.wanderingtable.core.domain.model.user.Role
import ru.gohasoft.wanderingtable.core.domain.model.user.User
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Forward
import ru.gohasoft.wanderingtable.feature.main.fake.FakeAuthRepository
import ru.gohasoft.wanderingtable.feature.main.fake.FakeNewsRepository
import ru.gohasoft.wanderingtable.feature.main.fake.FakeRouter
import ru.gohasoft.wanderingtable.feature.main.screen.newsdetail.NewsDetailEvent
import ru.gohasoft.wanderingtable.feature.main.screen.newsdetail.NewsDetailScreen
import ru.gohasoft.wanderingtable.feature.main.screen.newsdetail.NewsDetailViewModel

@OptIn(ExperimentalCoroutinesApi::class)
class NewsDetailViewModelTest {

    private val router = FakeRouter()
    private val auth = FakeAuthRepository()
    private val repository = FakeNewsRepository()
    private val post = NewsItem("n2", "Game night", "Join us", Instant.EPOCH, "author", "https://club.test/cover")

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repository.news = listOf(post)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @ParameterizedTest
    @CsvSource(
        "author, PLAYER, true",
        "other, CLUB_MANAGER, true",
        "other, NEWS_CREATOR, false",
        "other, PLAYER, false",
    )
    fun `only the author or a manager can open the editor`(id: String, role: Role, allowed: Boolean) = runTest {
        auth.getSessionResult = Result.Success(Session(User(id, "Alex", "alex@example.com", roles = listOf(role))))
        val viewModel = createViewModel()
        runCurrent()

        assertThat(viewModel.state.value.news?.imageUrl).isEqualTo(post.imageUrl)
        assertThat(viewModel.state.value.canEdit).isEqualTo(allowed)
        viewModel.onEvent(NewsDetailEvent.OnEditClick)

        if (allowed) {
            assertThat(router.executedCommands.single()).isInstanceOf(Forward::class)
        } else {
            assertThat(router.executedCommands).isEmpty()
        }
    }

    @Test
    fun `an anonymous reader sees a text only post without an edit action`() = runTest {
        repository.news = listOf(post.copy(imageUrl = null))
        val viewModel = createViewModel()
        runCurrent()

        assertThat(viewModel.state.value.news?.id).isEqualTo(post.id)
        assertThat(viewModel.state.value.news?.imageUrl).isNull()
        assertThat(viewModel.state.value.canEdit).isFalse()
        viewModel.onEvent(NewsDetailEvent.OnEditClick)
        assertThat(router.executedCommands).isEmpty()
    }

    @Test
    fun `detail selects its own component and ignores the feed variant`() = runTest {
        repository.news = listOf(post.copy(cardDocumentId = "card", detailDocumentId = "story"))
        val vm = createViewModel()
        runCurrent()
        val variant = RemoteUiVariant("story", "ru", true)
        vm.onEvent(NewsDetailEvent.OnVariant(variant.copy(id = "card")))
        assertThat(vm.state.value.variant).isNull()
        vm.onEvent(NewsDetailEvent.OnVariant(variant))
        runCurrent()
        assertThat(vm.state.value.variant).isEqualTo(variant)
        assertThat(vm.state.value.source).isNotNull()
    }

    private fun createViewModel() = NewsDetailViewModel(
        screen = NewsDetailScreen(post.id),
        router = router,
        authRepository = auth,
        newsRepository = repository,
        remoteUi = object : RemoteUiRepository {
            override fun <T : Any> getDocument(variant: RemoteUiVariant, decode: (ByteArray) -> T?) =
                kotlinx.coroutines.flow.flow<Result<T>> {
                    val file = java.io.File(requireNotNull(System.getProperty("support.testDocument")))
                    emit(Result.Success(decode(file.readBytes())))
                }
        },
    )
}
