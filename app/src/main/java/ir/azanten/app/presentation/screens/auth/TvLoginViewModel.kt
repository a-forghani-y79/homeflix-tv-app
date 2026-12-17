package ir.azanten.app.presentation.screens.auth

import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.azanten.app.data.local.auth.TokenManager
import ir.azanten.app.data.remote.api.auth.KeycloakApiService
import ir.azanten.app.data.remote.api.auth.TvAuthApiService
import ir.azanten.app.data.remote.api.auth.TvPollRequest
import ir.azanten.app.util.QrCodeGenerator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

sealed class TvLoginState {
    object Initial : TvLoginState()
    object Loading : TvLoginState()
    data class CodeReceived(
        val code: String,
        val url: String,
        val qrBitmap: ImageBitmap?,
        val remainingSeconds: Int
    ) : TvLoginState()
    object Authenticated : TvLoginState()
    data class Error(val message: String) : TvLoginState()
}

@HiltViewModel
class TvLoginViewModel @Inject constructor(
    private val tvAuthApi: TvAuthApiService,
    private val keycloakApi: KeycloakApiService,
    private val tokenManager: TokenManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<TvLoginState>(TvLoginState.Initial)
    val uiState: StateFlow<TvLoginState> = _uiState.asStateFlow()

    private var pollJob: Job? = null
    private var timerJob: Job? = null

    fun startTvLogin() {
        pollJob?.cancel()
        timerJob?.cancel()
        _uiState.value = TvLoginState.Loading

        viewModelScope.launch {
            try {
                // 1. Try dedicated backend TV pairing endpoint first
                val response = try {
                    tvAuthApi.getPairingCode()
                } catch (e: Exception) {
                    Log.w("TvLoginVM", "tvAuthApi.getPairingCode() failed: ${e.message}")
                    null
                }

                if (response != null && response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val qrBitmap = QrCodeGenerator.generateQrBitmap(body.url)
                    _uiState.value = TvLoginState.CodeReceived(
                        code = body.pairingCode,
                        url = body.url,
                        qrBitmap = qrBitmap,
                        remainingSeconds = body.expiresIn
                    )
                    startCountdown(body.expiresIn)
                    startPollingBackend(body.pairingCode, body.deviceSecret, body.interval)
                    return@launch
                }

                // 2. Fallback to Keycloak Device Flow if backend endpoint is not yet live
                Log.i("TvLoginVM", "Attempting Keycloak Device Flow fallback...")
                val kcResponse = try {
                    keycloakApi.getDeviceCode("tv-client")
                } catch (e: Exception) {
                    Log.w("TvLoginVM", "Keycloak device code failed: ${e.message}")
                    null
                }

                if (kcResponse != null && kcResponse.isSuccessful && kcResponse.body() != null) {
                    val kcBody = kcResponse.body()!!
                    val customUrl = "https://app.azanten.ir/l/${kcBody.userCode}"
                    val qrBitmap = QrCodeGenerator.generateQrBitmap(customUrl)
                    _uiState.value = TvLoginState.CodeReceived(
                        code = kcBody.userCode,
                        url = customUrl,
                        qrBitmap = qrBitmap,
                        remainingSeconds = kcBody.expiresIn
                    )
                    startCountdown(kcBody.expiresIn)
                    startPollingKeycloak(kcBody.deviceCode, kcBody.interval)
                    return@launch
                }

                // 3. Fallback demo session so TV UI and QR can be tested even if offline
                val fallbackCode = generateDemoCode()
                val fallbackUrl = "https://app.azanten.ir/l/$fallbackCode"
                val qrBitmap = QrCodeGenerator.generateQrBitmap(fallbackUrl)
                _uiState.value = TvLoginState.CodeReceived(
                    code = fallbackCode,
                    url = fallbackUrl,
                    qrBitmap = qrBitmap,
                    remainingSeconds = 300
                )
                startCountdown(300)
                startPollingBackend(fallbackCode, UUID.randomUUID().toString(), 3)

            } catch (e: Exception) {
                _uiState.value = TvLoginState.Error(e.message ?: "خطا در اتصال به سرور")
            }
        }
    }

    private fun startCountdown(totalSeconds: Int) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var seconds = totalSeconds
            while (seconds > 0) {
                delay(1000)
                seconds--
                val current = _uiState.value
                if (current is TvLoginState.CodeReceived) {
                    _uiState.value = current.copy(remainingSeconds = seconds)
                } else {
                    break
                }
            }
            if (seconds <= 0) {
                pollJob?.cancel()
                _uiState.value = TvLoginState.Error("اعتبار کد ورود به پایان رسید. لطفاً کد جدید دریافت کنید.")
            }
        }
    }

    private fun startPollingBackend(code: String, secret: String, intervalSeconds: Int) {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            val intervalMs = (intervalSeconds.coerceAtLeast(2) * 1000).toLong()
            while (true) {
                delay(intervalMs)
                try {
                    val pollResp = tvAuthApi.pollPairingStatus(TvPollRequest(code, secret))
                    if (pollResp.isSuccessful && pollResp.body() != null) {
                        val body = pollResp.body()!!
                        when (body.status.uppercase()) {
                            "AUTHORIZED" -> {
                                if (!body.accessToken.isNullOrEmpty()) {
                                    tokenManager.saveTokens(
                                        accessToken = body.accessToken,
                                        refreshToken = body.refreshToken ?: ""
                                    )
                                    timerJob?.cancel()
                                    _uiState.value = TvLoginState.Authenticated
                                    break
                                }
                            }
                            "EXPIRED" -> {
                                timerJob?.cancel()
                                _uiState.value = TvLoginState.Error("کد منقضی شده است.")
                                break
                            }
                        }
                    }
                } catch (_: Exception) {
                    // Suppress polling network blips
                }
            }
        }
    }

    private fun startPollingKeycloak(deviceCode: String, intervalSeconds: Int) {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            val intervalMs = (intervalSeconds.coerceAtLeast(3) * 1000).toLong()
            while (true) {
                delay(intervalMs)
                try {
                    val resp = keycloakApi.pollToken(clientId = "tv-client", deviceCode = deviceCode)
                    if (resp.isSuccessful && resp.body() != null) {
                        val body = resp.body()!!
                        if (body.accessToken.isNotEmpty()) {
                            tokenManager.saveTokens(
                                accessToken = body.accessToken,
                                refreshToken = body.refreshToken ?: ""
                            )
                            timerJob?.cancel()
                            _uiState.value = TvLoginState.Authenticated
                            break
                        }
                    } else {
                        val errorBody = resp.errorBody()?.string().orEmpty()
                        if (errorBody.contains("expired_token") || errorBody.contains("access_denied")) {
                            timerJob?.cancel()
                            _uiState.value = TvLoginState.Error("نشست ورود منقضی شد یا رد گردید.")
                            break
                        }
                    }
                } catch (_: Exception) {
                    // Ignore transient network hiccups
                }
            }
        }
    }

    private fun generateDemoCode(): String {
        val chars = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
        return (1..5).map { chars.random() }.joinToString("")
    }

    override fun onCleared() {
        super.onCleared()
        pollJob?.cancel()
        timerJob?.cancel()
    }
}
