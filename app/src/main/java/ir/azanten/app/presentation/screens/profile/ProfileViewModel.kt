package ir.azanten.app.presentation.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.azanten.app.data.local.auth.JwtClaims
import ir.azanten.app.data.remote.dto.AzEnumItemDto
import ir.azanten.app.data.remote.dto.AzProfileDto
import ir.azanten.app.data.repository.AzAntenRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val isLoading: Boolean = true,
    val claims: JwtClaims = JwtClaims(),
    val profiles: List<AzProfileDto> = emptyList(),
    val ageClasses: List<AzEnumItemDto> = emptyList(),
    val otpTargetProfile: AzProfileDto? = null,
    val showCreateDialog: Boolean = false,
    val actionBusy: Boolean = false,
    val statusMessage: String? = null
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val repository: AzAntenRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                coroutineScope {
                    val claimsDef = async { repository.jwtClaims.first() }
                    val profilesDef = async { repository.getUserProfiles().getOrNull().orEmpty() }
                    val ageDef = async { repository.getAgeClasses().getOrNull().orEmpty() }

                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        claims = claimsDef.await(),
                        profiles = profilesDef.await(),
                        ageClasses = ageDef.await()
                    )
                }
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    fun requestSwitchProfile(profile: AzProfileDto) {
        if (profile.id == _uiState.value.claims.selectedProfileId) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(actionBusy = true, statusMessage = null)
            repository.sendProfileChangeOtp().fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        actionBusy = false,
                        otpTargetProfile = profile
                    )
                },
                onFailure = {
                    _uiState.value = _uiState.value.copy(
                        actionBusy = false,
                        statusMessage = "خطا در ارسال کد تایید پیامکی"
                    )
                }
            )
        }
    }

    fun dismissOtpDialog() {
        _uiState.value = _uiState.value.copy(otpTargetProfile = null)
    }

    fun confirmSwitchProfile(otp: String) {
        val target = _uiState.value.otpTargetProfile ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(actionBusy = true, statusMessage = null)
            repository.switchProfile(target.id, otp).fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        actionBusy = false,
                        otpTargetProfile = null,
                        statusMessage = "پروفایل با موفقیت به «${target.name}» تغییر یافت"
                    )
                    load()
                },
                onFailure = { err ->
                    _uiState.value = _uiState.value.copy(
                        actionBusy = false,
                        statusMessage = err.message ?: "کد تایید نادرست است"
                    )
                }
            )
        }
    }

    fun openCreateDialog() {
        _uiState.value = _uiState.value.copy(showCreateDialog = true)
    }

    fun dismissCreateDialog() {
        _uiState.value = _uiState.value.copy(showCreateDialog = false)
    }

    fun createProfile(name: String, ageClass: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(actionBusy = true, statusMessage = null)
            repository.createProfile(name.trim(), ageClass).fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        actionBusy = false,
                        showCreateDialog = false,
                        statusMessage = "پروفایل جدید ایجاد شد"
                    )
                    load()
                },
                onFailure = { err ->
                    _uiState.value = _uiState.value.copy(
                        actionBusy = false,
                        statusMessage = err.message ?: "خطا در ایجاد پروفایل"
                    )
                }
            )
        }
    }

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            repository.logout()
            onLoggedOut()
        }
    }
}
