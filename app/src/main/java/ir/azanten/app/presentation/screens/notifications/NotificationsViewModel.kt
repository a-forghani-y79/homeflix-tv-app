package ir.azanten.app.presentation.screens.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.azanten.app.data.remote.dto.AzNotificationDto
import ir.azanten.app.data.repository.AzAntenRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class NotificationsUiState {
    object Loading : NotificationsUiState()
    data class Error(val message: String) : NotificationsUiState()
    data class Success(val notifications: List<AzNotificationDto>) : NotificationsUiState()
}

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val repository: AzAntenRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<NotificationsUiState>(NotificationsUiState.Loading)
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

    init {
        loadNotifications()
    }

    fun loadNotifications() {
        viewModelScope.launch {
            if (_uiState.value !is NotificationsUiState.Success) {
                _uiState.value = NotificationsUiState.Loading
            }
            repository.getNotifications(page = 0, size = 40).fold(
                onSuccess = { paged ->
                    _uiState.value = NotificationsUiState.Success(paged.content)
                },
                onFailure = { err ->
                    _uiState.value = NotificationsUiState.Error(err.message ?: "خطا در دریافت اعلانات")
                }
            )
        }
    }

    fun markSeen(notification: AzNotificationDto) {
        if (notification.seen) return
        viewModelScope.launch {
            val res = repository.markNotificationSeen(notification.id)
            if (res.isSuccess) {
                val current = _uiState.value as? NotificationsUiState.Success ?: return@launch
                _uiState.value = NotificationsUiState.Success(
                    current.notifications.map { if (it.id == notification.id) it.copy(seen = true) else it }
                )
            }
        }
    }

    fun markAllSeen() {
        viewModelScope.launch {
            val res = repository.markAllNotificationsSeen()
            if (res.isSuccess) {
                val current = _uiState.value as? NotificationsUiState.Success ?: return@launch
                _uiState.value = NotificationsUiState.Success(
                    current.notifications.map { it.copy(seen = true) }
                )
            }
        }
    }
}
