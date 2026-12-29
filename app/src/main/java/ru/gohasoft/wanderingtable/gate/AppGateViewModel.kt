package ru.gohasoft.wanderingtable.gate

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.gohasoft.wanderingtable.core.deeplink.DeepLink
import ru.gohasoft.wanderingtable.core.deeplink.DeepLinkCodec
import ru.gohasoft.wanderingtable.core.deeplink.DeepLinkRequest
import ru.gohasoft.wanderingtable.core.deeplink.isLinkId
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.firstSuccessOrErrorResult
import ru.gohasoft.wanderingtable.domain.notification.model.NotificationOpenRequest
import ru.gohasoft.wanderingtable.domain.auth.repository.AuthRepository
import ru.gohasoft.wanderingtable.domain.notification.repository.NotificationRepository
import ru.gohasoft.wanderingtable.core.presentation.navigation.AppEntryScreens
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.NewRoot
import ru.gohasoft.wanderingtable.core.presentation.navigation.router.Router
import ru.gohasoft.wanderingtable.core.presentation.navigation.screen.compose.ComposableScreen
import ru.gohasoft.wanderingtable.deeplink.DefaultDeepLinkManager

/** Owns the session and process-restorable request. Only the source knows how to acknowledge it. */
@HiltViewModel
internal class AppGateViewModel @Inject constructor(
    authRepository: AuthRepository,
    private val appEntryScreens: AppEntryScreens,
    private val savedStateHandle: SavedStateHandle,
    private val router: Router,
    private val notificationRepository: NotificationRepository,
    private val deepLinks: DefaultDeepLinkManager,
) : ViewModel() {
    private val _startDestination = MutableStateFlow<ComposableScreen?>(null)
    val startDestination = _startDestination.asStateFlow()
    val deepLinkState = deepLinks.state

    private var sessionResolved = false
    private var userId: String? = null
    private var navigationRoot: ComposableScreen? = null
    private val currentScreen = MutableStateFlow<ComposableScreen?>(null)
    private var processing: Job? = null

    init {
        restorePendingRequest()?.let(deepLinks::open)
        viewModelScope.launch {
            deepLinks.requests.collect { request ->
                if (request != null) {
                    processing?.cancel()
                    processing = null
                    savedStateHandle[PENDING_REQUEST] = request.requestId
                    savedStateHandle[PENDING_LINK] = request.deepLink?.let(DeepLinkCodec::encode)
                    savedStateHandle[PENDING_NOTIFICATION] = (request as? NotificationOpenRequest)?.notificationId
                    processIfReady()
                } else {
                    savedStateHandle.remove<String>(PENDING_REQUEST)
                    savedStateHandle.remove<String>(PENDING_LINK)
                    savedStateHandle.remove<String>(PENDING_NOTIFICATION)
                }
            }
        }
        viewModelScope.launch {
            authRepository.getSession().collect { result ->
                if (result is Result.Loading) return@collect
                val id = result.data?.user?.id
                if (userId != id) pauseProcessing()
                userId = id
                sessionResolved = true
                if (_startDestination.value == null) {
                    _startDestination.value = if (id == null) appEntryScreens.login() else appEntryScreens.home()
                }
                processIfReady()
            }
        }
    }

    fun onNotificationTapped(request: NotificationOpenRequest) {
        if (savedStateHandle.get<String>(LAST_REQUEST) == request.requestId) return
        savedStateHandle[LAST_REQUEST] = request.requestId
        deepLinks.open(request)
    }

    fun onNavigationUnavailable() {
        navigationRoot = null
        currentScreen.value = null
        pauseProcessing()
    }

    fun onNavigationChanged(root: ComposableScreen, current: ComposableScreen = root) {
        navigationRoot = root
        if (root != appEntryScreens.home()) pauseProcessing()
        currentScreen.value = current
        processIfReady()
    }

    private fun pauseProcessing() {
        processing?.cancel()
        processing = null
        deepLinks.pause()
    }

    private fun processIfReady() {
        val request = deepLinks.requests.value ?: return
        if (!sessionResolved || navigationRoot == null || processing?.isActive == true) return
        if (userId == null) {
            if (navigationRoot != appEntryScreens.login()) {
                navigationRoot = appEntryScreens.login()
                router.execute(NewRoot(appEntryScreens.login()))
            }
            return
        }
        // Login writes its session before its own NewRoot command lands.
        if (navigationRoot != appEntryScreens.home()) return
        processing = viewModelScope.launch(start = CoroutineStart.LAZY) {
            if (deepLinks.process(request, currentScreen) && request is NotificationOpenRequest) {
                viewModelScope.launch {
                    notificationRepository.markAsRead(request.notificationId).firstSuccessOrErrorResult()
                }
            }
        }
        processing?.start()
    }

    private fun restorePendingRequest(): DeepLinkRequest? {
        val id = savedStateHandle.get<String>(PENDING_REQUEST) ?: return null
        val notificationId = savedStateHandle.get<String>(PENDING_NOTIFICATION)
        val link = DeepLinkCodec.decode(savedStateHandle.get<String>(PENDING_LINK))
            ?: savedStateHandle.remove<String>("notification_pending_note")?.takeIf(::isLinkId)?.let(DeepLink::News)
            ?: savedStateHandle.remove<String>("notification_pending_event")?.takeIf(::isLinkId)?.let(DeepLink::Event)
        return if (notificationId != null) NotificationOpenRequest(id, notificationId, link)
        else link?.let { DeepLinkRequest.Direct(it, id) }
    }

    private companion object {
        const val LAST_REQUEST = "notification_last_request"
        const val PENDING_REQUEST = "notification_pending_request"
        const val PENDING_NOTIFICATION = "notification_pending_id"
        const val PENDING_LINK = "pending_deep_link"
    }
}
