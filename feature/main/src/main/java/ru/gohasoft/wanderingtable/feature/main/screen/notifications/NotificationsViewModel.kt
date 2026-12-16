package ru.gohasoft.wanderingtable.feature.main.screen.notifications

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.gohasoft.wanderingtable.core.domain.firstSuccessOrErrorResult
import ru.gohasoft.wanderingtable.core.domain.model.notification.Notification
import ru.gohasoft.wanderingtable.core.domain.repository.NotificationRepository
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Back
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.OpenLastExistingScreen
import ru.gohasoft.wanderingtable.feature.main.MainFeatureEnterScreen
import ru.gohasoft.wanderingtable.core.presentation.navigation.router.Router
import ru.gohasoft.wanderingtable.core.presentation.viewmodel.MviViewModel
import ru.gohasoft.wanderingtable.feature.main.mapper.toNotificationUi
import ru.gohasoft.wanderingtable.feature.main.screen.notifications.NotificationsEvent.OnBackClick
import ru.gohasoft.wanderingtable.feature.main.screen.notifications.NotificationsEvent.OnNotificationClick

/** Renders the local feed and opens the destination stored with each push. */
@HiltViewModel
internal class NotificationsViewModel @Inject constructor(
    private val router: Router,
    private val notificationRepository: NotificationRepository,
) : MviViewModel<NotificationsState, NotificationsEvent, Unit>() {

    private val _state = MutableStateFlow(NotificationsState())
    override val state: StateFlow<NotificationsState> = _state.asStateFlow()

    private var notifications: List<Notification> = emptyList()

    init {
        observeNotifications()
    }

    override fun onEvent(event: NotificationsEvent) {
        when (event) {
            OnBackClick -> router.execute(Back())
            is OnNotificationClick -> openNotification(event.notificationId)
        }
    }

    private fun observeNotifications() {
        viewModelScope.launch {
            notificationRepository.getNotifications().collect { result ->
                val notifications = result.data ?: return@collect
                this@NotificationsViewModel.notifications = notifications
                _state.update { current ->
                    current.copy(
                        isLoading = false,
                        notifications = notifications.map { notification: Notification ->
                            notification.toNotificationUi()
                        },
                    )
                }
            }
        }
    }

    private fun openNotification(notificationId: String) {
        notifications.find { it.id == notificationId }?.target?.let {
            router.execute(OpenLastExistingScreen(MainFeatureEnterScreen.notificationDetails(it)))
        }
        viewModelScope.launch {
            notificationRepository.markAsRead(notificationId)
                .firstSuccessOrErrorResult()
        }
    }
}
