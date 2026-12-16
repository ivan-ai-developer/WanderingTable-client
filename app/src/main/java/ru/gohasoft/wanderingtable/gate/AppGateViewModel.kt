package ru.gohasoft.wanderingtable.gate

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.firstSuccessOrErrorResult
import ru.gohasoft.wanderingtable.core.domain.model.notification.NotificationOpenRequest
import ru.gohasoft.wanderingtable.core.domain.model.notification.NotificationTarget
import ru.gohasoft.wanderingtable.core.domain.repository.AuthRepository
import ru.gohasoft.wanderingtable.core.domain.repository.NotificationRepository
import ru.gohasoft.wanderingtable.core.presentation.navigation.AppEntryScreens
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.NewRoot
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.OpenLastExistingScreen
import ru.gohasoft.wanderingtable.core.presentation.navigation.router.Router
import ru.gohasoft.wanderingtable.core.presentation.navigation.screen.compose.ComposableScreen

/** Resolves startup and defers notification taps until the authenticated navigation root is mounted. */
@HiltViewModel
internal class AppGateViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val appEntryScreens: AppEntryScreens,
    private val savedStateHandle: SavedStateHandle,
    private val router: Router,
    private val notificationRepository: NotificationRepository,
) : ViewModel() {

    private val _startDestination = MutableStateFlow<ComposableScreen?>(null)
    val startDestination: StateFlow<ComposableScreen?> = _startDestination.asStateFlow()

    private var sessionResolved = false
    private var hasSession = false
    private var navigationRoot: ComposableScreen? = null
    private var currentScreen: ComposableScreen? = null
    private var requestedRequestId: String? = null
    private var pendingRequest = restorePendingRequest()

    init {
        viewModelScope.launch {
            authRepository.getSession().collect { result ->
                if (result is Result.Loading) return@collect
                hasSession = result.data != null
                sessionResolved = true
                if (_startDestination.value == null) {
                    _startDestination.value =
                        if (hasSession) appEntryScreens.home()
                        else appEntryScreens.login()
                }
                openPendingNotification()
            }
        }
    }

    fun onNotificationTapped(request: NotificationOpenRequest) {
        if (savedStateHandle.get<String>(LAST_REQUEST) == request.requestId) return
        savedStateHandle[LAST_REQUEST] = request.requestId
        savedStateHandle[PENDING_REQUEST] = request.requestId
        savedStateHandle[PENDING_NOTIFICATION] = request.notificationId
        savedStateHandle[PENDING_NOTE] = (request.target as? NotificationTarget.News)?.noteId
        savedStateHandle[PENDING_EVENT] = (request.target as? NotificationTarget.Event)?.eventId
        pendingRequest = request
        openPendingNotification()
    }

    fun onNavigationUnavailable() {
        navigationRoot = null
        currentScreen = null
        requestedRequestId = null
    }

    fun onNavigationChanged(root: ComposableScreen, current: ComposableScreen = root) {
        navigationRoot = root
        if (root != appEntryScreens.home()) requestedRequestId = null
        currentScreen = current
        openPendingNotification()
    }

    private fun openPendingNotification() {
        val request = pendingRequest ?: return
        if (!sessionResolved || navigationRoot == null) return
        if (!hasSession) {
            requestedRequestId = null
            if (navigationRoot != appEntryScreens.login()) {
                navigationRoot = appEntryScreens.login()
                router.execute(NewRoot(appEntryScreens.login()))
            }
            return
        }
        // Login writes the session before issuing its own NewRoot. Wait for that command to land.
        if (navigationRoot != appEntryScreens.home()) return
        val destination = request.target?.let(appEntryScreens::notificationDetails)
        if (destination != null && currentScreen != destination) {
            if (requestedRequestId != request.requestId) {
                requestedRequestId = request.requestId
                router.execute(OpenLastExistingScreen(destination))
            }
            return
        }
        // Acknowledge only after NavDisplay mounts the destination, so a killed process can retry.
        pendingRequest = null
        requestedRequestId = null
        savedStateHandle.remove<String>(PENDING_REQUEST)
        savedStateHandle.remove<String>(PENDING_NOTIFICATION)
        savedStateHandle.remove<String>(PENDING_NOTE)
        savedStateHandle.remove<String>(PENDING_EVENT)
        viewModelScope.launch {
            notificationRepository.markAsRead(request.notificationId).firstSuccessOrErrorResult()
        }
    }

    private fun restorePendingRequest(): NotificationOpenRequest? {
        val requestId = savedStateHandle.get<String>(PENDING_REQUEST) ?: return null
        val notificationId = savedStateHandle.get<String>(PENDING_NOTIFICATION) ?: return null
        val noteId = savedStateHandle.get<String>(PENDING_NOTE)
        val eventId = savedStateHandle.get<String>(PENDING_EVENT)
        val target = when {
            noteId != null -> NotificationTarget.News(noteId)
            eventId != null -> NotificationTarget.Event(eventId)
            else -> null
        }
        return NotificationOpenRequest(requestId, notificationId, target)
    }

    private companion object {
        const val LAST_REQUEST = "notification_last_request"
        const val PENDING_REQUEST = "notification_pending_request"
        const val PENDING_NOTIFICATION = "notification_pending_id"
        const val PENDING_NOTE = "notification_pending_note"
        const val PENDING_EVENT = "notification_pending_event"
    }
}
