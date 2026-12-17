package ir.azanten.app.presentation.screens.club

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.azanten.app.data.remote.dto.ReferralMeDto
import ir.azanten.app.data.repository.AzAntenRepository
import ir.azanten.app.util.QrCodeGenerator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class ClubUiState {
    object Loading : ClubUiState()
    data class Success(
        val data: ReferralMeDto,
        val qrBitmap: ImageBitmap? = null,
        val statusMessage: String? = null
    ) : ClubUiState()
    data class Error(val message: String) : ClubUiState()
}

@HiltViewModel
class ClubViewModel @Inject constructor(
    private val repository: AzAntenRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ClubUiState>(ClubUiState.Loading)
    val uiState: StateFlow<ClubUiState> = _uiState.asStateFlow()

    init {
        loadClub()
    }

    fun loadClub(statusMessage: String? = null) {
        viewModelScope.launch {
            _uiState.value = ClubUiState.Loading
            repository.getMyReferral()
                .onSuccess { dto ->
                    val qr = dto.shareUrl.takeIf { it.isNotBlank() }?.let {
                        runCatching { QrCodeGenerator.generateQrBitmap(it) }.getOrNull()
                    }
                    _uiState.value = ClubUiState.Success(dto, qr, statusMessage)
                }
                .onFailure {
                    _uiState.value = ClubUiState.Error(it.message ?: "خطا در دریافت اطلاعات باشگاه مشتریان")
                }
        }
    }

    fun claimMission(missionId: Long) {
        viewModelScope.launch {
            repository.claimMissionReward(missionId)
                .onSuccess { res ->
                    loadClub(res.message ?: "پاداش اشتراک با موفقیت فعال شد!")
                }
                .onFailure { err ->
                    val current = _uiState.value
                    if (current is ClubUiState.Success) {
                        _uiState.value = current.copy(statusMessage = err.message ?: "خطا در دریافت پاداش")
                    }
                }
        }
    }
}
