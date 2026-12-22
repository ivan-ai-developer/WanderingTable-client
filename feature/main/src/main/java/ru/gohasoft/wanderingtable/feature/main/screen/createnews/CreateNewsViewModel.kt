package ru.gohasoft.wanderingtable.feature.main.screen.createnews

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.firstSuccessOrErrorResult
import ru.gohasoft.wanderingtable.core.domain.orUnknownErrorResult
import ru.gohasoft.wanderingtable.core.domain.repository.NewsRepository
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Back
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.ShowSnackbar
import ru.gohasoft.wanderingtable.core.presentation.navigation.router.Router
import ru.gohasoft.wanderingtable.core.presentation.utils.SnackbarScreenConfig
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource.StringResource
import ru.gohasoft.wanderingtable.core.presentation.viewmodel.MviViewModel
import ru.gohasoft.wanderingtable.feature.main.R
import ru.gohasoft.wanderingtable.feature.main.mapper.toLoadError
import ru.gohasoft.wanderingtable.feature.main.mapper.toPostNewsError
import ru.gohasoft.wanderingtable.feature.main.screen.createnews.CreateNewsEvent.OnBackClick
import ru.gohasoft.wanderingtable.feature.main.screen.createnews.CreateNewsEvent.OnContentChanged
import ru.gohasoft.wanderingtable.feature.main.screen.createnews.CreateNewsEvent.OnImageSelected
import ru.gohasoft.wanderingtable.feature.main.screen.createnews.CreateNewsEvent.OnRemoveImageClick
import ru.gohasoft.wanderingtable.feature.main.screen.createnews.CreateNewsEvent.OnRetryClick
import ru.gohasoft.wanderingtable.feature.main.screen.createnews.CreateNewsEvent.OnSubmitClick
import ru.gohasoft.wanderingtable.feature.main.screen.createnews.CreateNewsEvent.OnTitleChanged

@HiltViewModel(assistedFactory = CreateNewsViewModel.Factory::class)
internal class CreateNewsViewModel @AssistedInject constructor(
    @Assisted private val screen: CreateNewsScreen,
    private val savedStateHandle: SavedStateHandle,
    private val router: Router,
    private val newsRepository: NewsRepository,
) : MviViewModel<CreateNewsState, CreateNewsEvent, Unit>() {

    @AssistedFactory
    interface Factory {
        fun create(screen: CreateNewsScreen): CreateNewsViewModel
    }

    private val _state = MutableStateFlow(
        CreateNewsState(
            isEditing = screen.newsId != null,
            title = savedStateHandle[KEY_TITLE] ?: "",
            content = savedStateHandle[KEY_CONTENT] ?: "",
            imageUri = savedStateHandle[KEY_IMAGE_URI],
            removeImage = savedStateHandle[KEY_REMOVE_IMAGE] ?: false,
        )
    )
    override val state: StateFlow<CreateNewsState> = _state.asStateFlow()

    init {
        screen.newsId?.let(::loadPost)
    }

    override fun onEvent(event: CreateNewsEvent) {
        val current = state.value
        if (current.isSubmitting) return
        val formReady = !current.isLoading && current.loadError == null
        if (!formReady && event != OnBackClick && event != OnRetryClick) return
        when (event) {
            OnBackClick -> router.execute(Back())
            OnRetryClick -> if (current.loadError != null) screen.newsId?.let(::loadPost)
            is OnTitleChanged -> updateTitle(event.title)
            is OnContentChanged -> updateContent(event.content)
            is OnImageSelected -> updateImage(event.uri)
            OnRemoveImageClick -> updateImage(null)
            OnSubmitClick -> submit()
        }
    }

    private fun loadPost(id: String) {
        _state.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            // Seed the fields once. A later feed refresh must not overwrite user input.
            val result = newsRepository.getNewsItem(id).firstSuccessOrErrorResult().orUnknownErrorResult()
            val news = result.data
            _state.update {
                if (news == null) {
                    it.copy(
                        isLoading = false,
                        loadError = (result as? Result.Error)?.error?.toLoadError()
                            ?: StringResource(R.string.main_error_not_found),
                    )
                } else {
                    it.copy(
                        isLoading = false,
                        title = savedStateHandle[KEY_TITLE] ?: news.title,
                        content = savedStateHandle[KEY_CONTENT] ?: news.content,
                        originalImageUrl = news.imageUrl,
                    )
                }
            }
        }
    }

    private fun updateImage(uri: String?) {
        val remove = uri == null && state.value.originalImageUrl != null
        savedStateHandle[KEY_IMAGE_URI] = uri
        savedStateHandle[KEY_REMOVE_IMAGE] = remove
        _state.update { it.copy(imageUri = uri, removeImage = remove, formError = null) }
    }

    private fun updateTitle(title: String) {
        savedStateHandle[KEY_TITLE] = title
        _state.update { it.copy(title = title, formError = null) }
    }

    private fun updateContent(content: String) {
        savedStateHandle[KEY_CONTENT] = content
        _state.update { it.copy(content = content, formError = null) }
    }

    private fun submit() {
        val current = _state.value
        if (current.title.isBlank()) {
            _state.update { it.copy(formError = StringResource(R.string.create_news_error_no_title)) }
            return
        }
        _state.update { it.copy(isSubmitting = true, formError = null) }
        viewModelScope.launch {
            val result = newsRepository.postNews(
                newsId = screen.newsId,
                title = current.title.trim(),
                content = current.content.trim(),
                imageUri = current.imageUri,
                removeImage = current.removeImage,
            ).firstSuccessOrErrorResult().orUnknownErrorResult()
            if (result is Result.Error) {
                _state.update { it.copy(isSubmitting = false, formError = result.error.toPostNewsError()) }
                return@launch
            }
            savedStateHandle.remove<String>(KEY_TITLE)
            savedStateHandle.remove<String>(KEY_CONTENT)
            savedStateHandle.remove<String>(KEY_IMAGE_URI)
            savedStateHandle.remove<Boolean>(KEY_REMOVE_IMAGE)
            val confirmation = if (current.isEditing) R.string.edit_news_saved else R.string.create_news_posted
            router.execute(
                Back(),
                ShowSnackbar(
                    SnackbarScreenConfig { message(StringResource(confirmation)) }
                ),
            )
        }
    }

    private companion object {
        const val KEY_TITLE = "draft_title"
        const val KEY_CONTENT = "draft_content"
        const val KEY_IMAGE_URI = "draft_image_uri"
        const val KEY_REMOVE_IMAGE = "draft_remove_image"
    }
}
