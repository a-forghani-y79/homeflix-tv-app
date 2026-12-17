package ir.azanten.app.presentation.screens.auth

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.azanten.app.data.local.auth.TokenManager
import ir.azanten.app.data.remote.api.auth.KeycloakApiService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class RegularLoginState {
    object Idle : RegularLoginState()
    object ExchangingToken : RegularLoginState()
    object Authenticated : RegularLoginState()
    data class Error(val message: String) : RegularLoginState()
}

@HiltViewModel
class RegularLoginViewModel @Inject constructor(
    private val keycloakApi: KeycloakApiService,
    private val tokenManager: TokenManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<RegularLoginState>(RegularLoginState.Idle)
    val uiState: StateFlow<RegularLoginState> = _uiState.asStateFlow()

    val keycloakAuthUrl: String
        get() {
            val base = "https://keycloak.azanten.ir/realms/az-anten/protocol/openid-connect/auth"
            return Uri.parse(base).buildUpon()
                .appendQueryParameter("client_id", "az-anten-ui")
                .appendQueryParameter("response_type", "code")
                .appendQueryParameter("scope", "openid profile email")
                .appendQueryParameter("redirect_uri", REDIRECT_URI)
                .build()
                .toString()
        }

    private var isCodeExchanging = false

    fun handleRedirectUrl(url: String): Boolean {
        if (!url.startsWith(REDIRECT_URI)) return false

        val uri = Uri.parse(url)
        val code = uri.getQueryParameter("code")
        if (!code.isNullOrEmpty()) {
            if (!isCodeExchanging) {
                isCodeExchanging = true
                exchangeCodeForToken(code)
            }
            return true
        }

        val error = uri.getQueryParameter("error") ?: uri.getQueryParameter("error_description")
        if (!error.isNullOrEmpty()) {
            _uiState.value = RegularLoginState.Error("خطا در ورود: $error")
            return true
        }

        return false
    }

    private fun exchangeCodeForToken(code: String) {
        _uiState.value = RegularLoginState.ExchangingToken
        viewModelScope.launch {
            try {
                val response = keycloakApi.exchangeCodeForToken(
                    clientId = "az-anten-ui",
                    code = code,
                    redirectUri = REDIRECT_URI
                )

                if (response.isSuccessful && response.body() != null) {
                    val tokenResponse = response.body()!!
                    tokenManager.saveTokens(
                        accessToken = tokenResponse.accessToken,
                        refreshToken = tokenResponse.refreshToken ?: ""
                    )
                    _uiState.value = RegularLoginState.Authenticated
                } else {
                    val err = response.errorBody()?.string() ?: response.message()
                    Log.e("RegularLoginVM", "Token exchange failed: $err")
                    isCodeExchanging = false
                    _uiState.value = RegularLoginState.Error("دریافت توکن با خطا مواجه شد. لطفاً دوباره تلاش کنید.")
                }
            } catch (e: Exception) {
                Log.e("RegularLoginVM", "Token exchange exception", e)
                isCodeExchanging = false
                _uiState.value = RegularLoginState.Error(e.message ?: "خطای ارتباط با سرور")
            }
        }
    }

    companion object {
        const val REDIRECT_URI = "https://app.azanten.ir/silent-check-sso.html"
    }
}
