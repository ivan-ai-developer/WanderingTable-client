package ru.gohasoft.wanderingtable.feature.main.screen.newsdetail

import ru.gohasoft.wanderingtable.core.domain.model.remoteui.RemoteUiVariant
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteDocumentSource
import ru.gohasoft.wanderingtable.core.domain.repository.RemoteUiRepository

import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.model.user.Role
import ru.gohasoft.wanderingtable.core.domain.repository.AuthRepository
import ru.gohasoft.wanderingtable.core.domain.repository.NewsRepository
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Back
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Forward
import ru.gohasoft.wanderingtable.core.presentation.navigation.router.Router
import ru.gohasoft.wanderingtable.core.presentation.viewmodel.MviViewModel
import ru.gohasoft.wanderingtable.feature.main.mapper.toLoadError
import ru.gohasoft.wanderingtable.feature.main.mapper.toNewsItemUi
import ru.gohasoft.wanderingtable.feature.main.screen.createnews.CreateNewsScreen
import ru.gohasoft.wanderingtable.feature.main.screen.newsdetail.NewsDetailEvent.OnBackClick
import ru.gohasoft.wanderingtable.feature.main.screen.newsdetail.NewsDetailEvent.OnRetryClick

@HiltViewModel(assistedFactory = NewsDetailViewModel.Factory::class)
internal class NewsDetailViewModel @AssistedInject constructor(
    @Assisted private val screen: NewsDetailScreen,
    private val router: Router,
    private val authRepository: AuthRepository,
    private val remoteUi: RemoteUiRepository,
    private val newsRepository: NewsRepository,
) : MviViewModel<NewsDetailState, NewsDetailEvent, Unit>() {

    @AssistedFactory
    interface Factory {
        fun create(screen: NewsDetailScreen): NewsDetailViewModel
    }

    private val _state = MutableStateFlow(NewsDetailState())
    override val state: StateFlow<NewsDetailState> = _state.asStateFlow()

    private var hasResumed = false
    private var loadJob: Job? = null

    init {
        load()
    }

    override fun onEvent(event: NewsDetailEvent) {
        when (event) {
            is NewsDetailEvent.OnVariant -> if (event.variant != state.value.variant) loadDocument(event.variant)
            NewsDetailEvent.OnResume -> {
                if (hasResumed) state.value.variant?.let(::loadDocument)
                if (hasResumed && !_state.value.isLoading) load()
                hasResumed = true
            }
            OnBackClick -> router.execute(Back())
            NewsDetailEvent.OnEditClick -> if (state.value.canEdit) {
                router.execute(Forward(CreateNewsScreen(newsId = screen.newsId)))
            }
            OnRetryClick -> load()
        }
    }

    private var documentJob: Job? = null

    private fun loadDocument(variant: RemoteUiVariant) {
        if (variant.id != state.value.news?.detailDocumentId || variant.id == RemoteUiVariant.SUPPORT) return
        documentJob?.cancel()
        _state.update { it.copy(variant = variant, source = it.source.takeIf { _ -> it.variant == variant }) }
        documentJob = viewModelScope.launch {
            remoteUi.getDocument(variant, RemoteDocumentSource.Companion::decode).collect { result ->
                _state.update { current ->
                    if (current.variant != variant || !result.isSuccess) current else current.copy(source = result.data)
                }
            }
        }
    }

    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.update { it.copy(isLoading = it.news == null, error = null) }
            // Room emits the saved post as soon as the editor writes it.
            combine(
                authRepository.getSession(),
                newsRepository.getNewsItem(screen.newsId),
            ) { session, result ->
                val user = session.data?.user
                val news = result.data
                NewsDetailState(
                    isLoading = news == null && result.isLoading,
                    news = news?.toNewsItemUi(currentUserId = user?.id),
                    canEdit = news != null && user != null &&
                        (user.id == news.ownerId || Role.CLUB_MANAGER in user.roles),
                    error = if (news == null && result is Result.Error) result.error.toLoadError() else null,
                )
            }.collect { detail ->
                if (detail.news?.detailDocumentId != state.value.variant?.id) documentJob?.cancel()
                _state.update {
                    if (detail.news?.detailDocumentId == it.variant?.id) {
                        detail.copy(variant = it.variant, source = it.source)
                    } else detail
                }
            }
        }
    }
}
