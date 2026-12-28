package ru.gohasoft.wanderingtable.feature.main.screen.support

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.exception.NetworkException
import ru.gohasoft.wanderingtable.core.domain.model.remoteui.RemoteUiVariant
import ru.gohasoft.wanderingtable.core.domain.repository.RemoteUiRepository
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Back
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.ShowSnackbar
import ru.gohasoft.wanderingtable.core.presentation.navigation.router.Router
import ru.gohasoft.wanderingtable.core.presentation.utils.SnackbarScreenConfig
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource.StringResource
import ru.gohasoft.wanderingtable.core.presentation.viewmodel.MviViewModel
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteDocument
import ru.gohasoft.wanderingtable.core.domain.model.remoteui.isRemoteDialNumber
import ru.gohasoft.wanderingtable.feature.main.R
import ru.gohasoft.wanderingtable.feature.main.mapper.toLoadError

@HiltViewModel
internal class SupportViewModel @Inject constructor(
    private val router: Router,
    private val repository: RemoteUiRepository,
) : MviViewModel<SupportState, SupportEvent, SupportEffect>() {

    private val _state = MutableStateFlow<SupportState>(SupportState.Loading)
    override val state = _state.asStateFlow()

    private var request: SupportEvent.OnLoad? = null
    private var loadJob: Job? = null

    override fun onEvent(event: SupportEvent) {
        when (event) {
            is SupportEvent.OnLoad -> if (event != request) load(event)
            SupportEvent.OnRetryClick -> {
                val current = state.value
                if (current is SupportState.Error || current is SupportState.Ready && current.refreshFailed) {
                    request?.let(::load)
                }
            }
            SupportEvent.OnBackClick -> router.execute(Back())
            is SupportEvent.OnCallClick -> {
                if (state.value !is SupportState.Ready) return
                if (isRemoteDialNumber(event.number)) {
                    emitEffect(SupportEffect.OpenDialer(event.number))
                } else {
                    loadJob?.cancel()
                    _state.update { invalidDocument() }
                }
            }
            is SupportEvent.OnDialerUnavailable -> router.execute(
                ShowSnackbar(
                    SnackbarScreenConfig {
                        message(StringResource(R.string.support_no_dialer, listOf(event.number)))
                    },
                ),
            )
        }
    }

    private fun load(options: SupportEvent.OnLoad) {
        loadJob?.cancel()
        request = options
        _state.update { SupportState.Loading }
        loadJob = viewModelScope.launch {
            val variant = RemoteUiVariant(RemoteUiVariant.SUPPORT, options.language, options.dark)
            repository.getDocument(variant, RemoteDocument.Companion::decode).collect { result ->
                _state.update { result.toState() }
            }
        }
    }

    private fun Result<RemoteDocument>.toState(): SupportState {
        data?.let { return SupportState.Ready(it, refreshFailed = isError) }
        return when (this) {
            is Result.Loading -> SupportState.Loading
            is Result.Error -> when (error) {
                is NetworkException.Serialization, is NetworkException.PayloadTooLarge -> invalidDocument()
                else -> SupportState.Error(error.toLoadError())
            }
            is Result.Success -> invalidDocument()
        }
    }

    private fun invalidDocument() = SupportState.Error(StringResource(R.string.support_invalid_document))
}
