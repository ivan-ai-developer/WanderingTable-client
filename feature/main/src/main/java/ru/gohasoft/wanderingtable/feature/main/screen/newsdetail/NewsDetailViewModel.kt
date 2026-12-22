package ru.gohasoft.wanderingtable.feature.main.screen.newsdetail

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
            NewsDetailEvent.OnResume -> {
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
            }.collect { detail -> _state.update { detail } }
        }
    }
}
