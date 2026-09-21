package com.homeflix.tv.presentation.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.homeflix.tv.data.local.auth.TokenManager
import com.homeflix.tv.data.remote.api.auth.KeycloakApiService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class DeviceFlowState {
    object Initial : DeviceFlowState()
    object Loading : DeviceFlowState()
    data class CodeReceived(val userCode: String, val verificationUri: String) : DeviceFlowState()
    object Authenticated : DeviceFlowState()
    data class Error(val message: String) : DeviceFlowState()
}

@HiltViewModel
class DeviceFlowViewModel @Inject constructor(
    private val keycloakApi: KeycloakApiService,
    private val tokenManager: TokenManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<DeviceFlowState>(DeviceFlowState.Initial)
    val uiState: StateFlow<DeviceFlowState> = _uiState.asStateFlow()

    // Placeholder: Replace with actual client ID
    private val clientId = "tv-client"

    fun startDeviceFlow() {
        viewModelScope.launch {
            _uiState.value = DeviceFlowState.Loading
            try {
                val response = keycloakApi.getDeviceCode(clientId)
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    _uiState.value = DeviceFlowState.CodeReceived(
                        userCode = body.userCode,
                        verificationUri = body.verificationUri
                    )
                    pollForToken(body.deviceCode, body.interval)
                } else {
                    _uiState.value = DeviceFlowState.Error("Failed to fetch device code. Server returned: ${response.code()}")
                }
            } catch (e: Exception) {
                _uiState.value = DeviceFlowState.Error(e.message ?: "Network error occurred")
            }
        }
    }

    private suspend fun pollForToken(deviceCode: String, intervalSeconds: Int) {
        val intervalMs = (intervalSeconds * 1000).toLong()
        var polling = true

        while (polling) {
            delay(intervalMs)
            try {
                val response = keycloakApi.pollToken(clientId = clientId, deviceCode = deviceCode)
                
                if (response.isSuccessful && response.body() != null) {
                    val tokenResponse = response.body()!!
                    
                    if (tokenResponse.accessToken.isNotEmpty()) {
                        tokenManager.saveTokens(
                            accessToken = tokenResponse.accessToken,
                            refreshToken = tokenResponse.refreshToken ?: ""
                        )
                        _uiState.value = DeviceFlowState.Authenticated
                        polling = false
                    }
                } else {
                    // Check for specific OAuth2 errors like "authorization_pending"
                    // If it's just pending, we silently continue the loop.
                    // If it's expired or denied, we stop polling.
                    val errorBody = response.errorBody()?.string() ?: ""
                    if (errorBody.contains("expired_token") || errorBody.contains("access_denied")) {
                        _uiState.value = DeviceFlowState.Error("Login session expired or denied. Please try again.")
                        polling = false
                    }
                }
            } catch (e: Exception) {
                // Ignore network errors during polling to keep trying (e.g. slight connection drop)
            }
        }
    }
}
