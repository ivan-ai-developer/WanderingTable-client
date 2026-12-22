package ru.gohasoft.wanderingtable.feature.main.createnews

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.exception.NetworkException
import ru.gohasoft.wanderingtable.core.domain.model.news.NewsItem
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Back
import ru.gohasoft.wanderingtable.feature.main.fake.FakeNewsRepository
import ru.gohasoft.wanderingtable.feature.main.fake.FakeNewsRepository.PostedNews
import ru.gohasoft.wanderingtable.feature.main.fake.FakeRouter
import ru.gohasoft.wanderingtable.feature.main.screen.createnews.CreateNewsEvent.OnContentChanged
import ru.gohasoft.wanderingtable.feature.main.screen.createnews.CreateNewsEvent.OnImageSelected
import ru.gohasoft.wanderingtable.feature.main.screen.createnews.CreateNewsEvent.OnRemoveImageClick
import ru.gohasoft.wanderingtable.feature.main.screen.createnews.CreateNewsEvent.OnRetryClick
import ru.gohasoft.wanderingtable.feature.main.screen.createnews.CreateNewsEvent.OnSubmitClick
import ru.gohasoft.wanderingtable.feature.main.screen.createnews.CreateNewsEvent.OnTitleChanged
import ru.gohasoft.wanderingtable.feature.main.screen.createnews.CreateNewsScreen
import ru.gohasoft.wanderingtable.feature.main.screen.createnews.CreateNewsViewModel

@OptIn(ExperimentalCoroutinesApi::class)
class CreateNewsViewModelTest {

    private val router = FakeRouter()
    private val repository = FakeNewsRepository()
    private val savedState = SavedStateHandle()
    private val post = NewsItem("n2", "Game night", "Join us", Instant.EPOCH, "author", "https://club.test/cover")
    private val selectedImage = "content://picker/photo/7"

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repository.news = listOf(post)
        repository.postNewsResult = Result.Success(post)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `a new post sends the chosen image without a post id and clears the draft`() = runTest {
        val editor = createViewModel()
        assertThat(editor.state.value.isEditing).isFalse()
        editor.onEvent(OnTitleChanged("  Chess  "))
        editor.onEvent(OnContentChanged("  Tonight  "))
        editor.onEvent(OnImageSelected(selectedImage))
        editor.onEvent(OnSubmitClick)

        assertThat(repository.postedNews.single())
            .isEqualTo(PostedNews(null, "Chess", "Tonight", selectedImage, removeImage = false))
        assertThat(router.executedCommands.first()).isInstanceOf(Back::class)
        val nextDraft = createViewModel().state.value
        assertThat(nextDraft.title).isEmpty()
        assertThat(nextDraft.content).isEmpty()
        assertThat(nextDraft.image).isNull()
    }

    @Test
    fun `discarding a new selection leaves a text only post`() = runTest {
        val editor = createViewModel()
        editor.onEvent(OnTitleChanged("Chess"))
        editor.state.test {
            assertThat(awaitItem().image).isNull()
            editor.onEvent(OnImageSelected(selectedImage))
            assertThat(awaitItem().image).isEqualTo(selectedImage)
            editor.onEvent(OnRemoveImageClick)
            assertThat(awaitItem().image).isNull()
        }
        editor.onEvent(OnSubmitClick)

        assertThat(repository.postedNews.single())
            .isEqualTo(PostedNews(null, "Chess", "", null, removeImage = false))
    }

    @Test
    fun `an edit starts with the existing post and keeps its image on text changes`() = runTest {
        val editor = createViewModel(post.id)
        val state = editor.state.value
        assertThat(state.isEditing).isTrue()
        assertThat(state.title).isEqualTo(post.title)
        assertThat(state.content).isEqualTo(post.content)
        assertThat(state.image).isEqualTo(post.imageUrl)

        editor.onEvent(OnContentChanged("Next Friday"))
        editor.onEvent(OnSubmitClick)

        assertThat(repository.postedNews.single())
            .isEqualTo(PostedNews(post.id, post.title, "Next Friday", null, removeImage = false))
    }

    @Test
    fun `a replacement cancels removal and survives recreation with the edited text`() = runTest {
        val editor = createViewModel(post.id)
        editor.onEvent(OnTitleChanged("New time"))
        editor.onEvent(OnContentChanged(""))
        editor.onEvent(OnRemoveImageClick)
        editor.onEvent(OnImageSelected(selectedImage))

        val restored = createViewModel(post.id)
        assertThat(restored.state.value.image).isEqualTo(selectedImage)
        restored.onEvent(OnSubmitClick)

        assertThat(repository.postedNews.single())
            .isEqualTo(PostedNews(post.id, "New time", "", selectedImage, removeImage = false))
    }

    @Test
    fun `removing the existing image survives recreation without sending the previous selection`() = runTest {
        val editor = createViewModel(post.id)
        editor.onEvent(OnImageSelected(selectedImage))
        editor.onEvent(OnRemoveImageClick)

        val restored = createViewModel(post.id)
        assertThat(restored.state.value.image).isNull()
        restored.onEvent(OnSubmitClick)

        assertThat(repository.postedNews.single())
            .isEqualTo(PostedNews(post.id, post.title, post.content, null, removeImage = true))
    }

    @Test
    fun `a missing post blocks editing until retry loads it`() = runTest {
        repository.news = emptyList()
        val editor = createViewModel(post.id)
        assertThat(editor.state.value.loadError).isNotNull()
        editor.onEvent(OnTitleChanged("Wrong post"))
        editor.onEvent(OnSubmitClick)
        assertThat(repository.postedNews).isEmpty()

        repository.news = listOf(post)
        editor.onEvent(OnRetryClick)
        assertThat(editor.state.value.loadError).isNull()
        assertThat(editor.state.value.title).isEqualTo(post.title)
    }

    @Test
    fun `a rejected edit keeps the draft open with its selected image`() = runTest {
        repository.postNewsResult = Result.Error(NetworkException.Forbidden())
        val editor = createViewModel(post.id)
        editor.onEvent(OnImageSelected(selectedImage))
        editor.onEvent(OnSubmitClick)

        assertThat(editor.state.value.isSubmitting).isFalse()
        assertThat(editor.state.value.formError).isNotNull()
        assertThat(editor.state.value.image).isEqualTo(selectedImage)
        assertThat(router.executedCommands).isEmpty()
    }

    private fun createViewModel(newsId: String? = null) = CreateNewsViewModel(
        screen = CreateNewsScreen(newsId),
        savedStateHandle = savedState,
        router = router,
        newsRepository = repository,
    )
}
