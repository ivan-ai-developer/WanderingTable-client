package ru.gohasoft.wanderingtable.feature.main.screen.support

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.firstSuccessOrErrorResult
import ru.gohasoft.wanderingtable.core.domain.orUnknownErrorResult
import ru.gohasoft.wanderingtable.core.domain.repository.SupportRepository
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Back
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.ShowSnackbar
import ru.gohasoft.wanderingtable.core.presentation.navigation.router.Router
import ru.gohasoft.wanderingtable.core.presentation.utils.SnackbarScreenConfig
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource.StringResource
import ru.gohasoft.wanderingtable.core.presentation.viewmodel.MviViewModel
import ru.gohasoft.wanderingtable.feature.main.R
import ru.gohasoft.wanderingtable.feature.main.mapper.toLoadError

@HiltViewModel
internal class SupportViewModel @Inject constructor(
    private val router: Router,
    private val repository: SupportRepository,
) : MviViewModel<SupportState, SupportEvent, SupportEffect>() {

    private val _state = MutableStateFlow<SupportState>(SupportState.Loading)
    override val state = _state.asStateFlow()

    private var request: SupportEvent.OnLoad? = null
    private var loadJob: Job? = null

    override fun onEvent(event: SupportEvent) {
        when (event) {
            is SupportEvent.OnLoad -> if (event != request) load(event)
            SupportEvent.OnRetryClick -> if (state.value is SupportState.Error) request?.let(::load)
            SupportEvent.OnBackClick -> router.execute(Back())
            is SupportEvent.OnCallClick -> {
                if (state.value !is SupportState.Ready) return
                if (PHONE.matches(event.number)) {
                    emitEffect(SupportEffect.OpenDialer(event.number))
                } else {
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
            val result = repository.getDocument(options.language, options.dark)
                .firstSuccessOrErrorResult().orUnknownErrorResult()
            val next = when (result) {
                is Result.Error -> SupportState.Error(result.error.toLoadError())
                else -> withContext(Dispatchers.Default) {
                    try {
                        SupportState.Ready(decodeSupportDocument(requireNotNull(result.data)))
                    } catch (_: RuntimeException) {
                        invalidDocument()
                    }
                }
            }
            _state.update { next }
        }
    }

    private fun invalidDocument() = SupportState.Error(StringResource(R.string.support_invalid_document))

    private companion object {
        // Only allow a phone number. Remote content cannot supply an intent, URI or service code.
        val PHONE = Regex("""\+[1-9][0-9]{6,14}""")
    }
}
