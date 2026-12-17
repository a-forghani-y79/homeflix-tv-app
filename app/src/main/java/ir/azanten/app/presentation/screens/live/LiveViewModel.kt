package ir.azanten.app.presentation.screens.live

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.azanten.app.data.remote.dto.AzMediaCardItem
import ir.azanten.app.data.repository.AzAntenRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class LiveUiState {
    object Loading : LiveUiState()
    data class Error(val message: String) : LiveUiState()
    data class Success(val lives: List<AzMediaCardItem>) : LiveUiState()
}

@HiltViewModel
class LiveViewModel @Inject constructor(
    private val repository: AzAntenRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<LiveUiState>(LiveUiState.Loading)
    val uiState: StateFlow<LiveUiState> = _uiState.asStateFlow()

    init {
        loadLives()
    }

    fun loadLives() {
        viewModelScope.launch {
            _uiState.value = LiveUiState.Loading
            val tier = repository.deviceTier()
            repository.getLives(page = 0, size = 30).fold(
                onSuccess = { paged ->
                    val items = paged.content.map { with(repository) { it.toCardItem(tier) } }
                    _uiState.value = LiveUiState.Success(items)
                },
                onFailure = { err ->
                    _uiState.value = LiveUiState.Error(err.message ?: "خطا در دریافت لیست پخش زنده")
                }
            )
        }
    }
}
