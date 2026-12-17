package ir.azanten.app.data.remote.api.auth

import android.util.Log
import ir.azanten.app.data.local.auth.TokenManager
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Automatically refreshes expired Keycloak access tokens on HTTP 401
 * using the stored refresh_token.
 */
@Singleton
class TokenAuthenticator @Inject constructor(
    private val tokenManager: TokenManager,
    private val keycloakApiService: KeycloakApiService
) : Authenticator {

    private val lock = Any()

    override fun authenticate(route: Route?, response: Response): Request? {
        // Avoid infinite retry loops
        if (responseCount(response) >= 2) {
            return null
        }

        val failedToken = response.request.header("Authorization")?.removePrefix("Bearer ")?.trim()

        synchronized(lock) {
            val currentAccess = runBlocking { tokenManager.getAccessTokenSync() }
            // Another concurrent request already refreshed the token
            if (!currentAccess.isNullOrBlank() && currentAccess != failedToken) {
                return response.request.newBuilder()
                    .header("Authorization", "Bearer $currentAccess")
                    .build()
            }

            val refreshToken = runBlocking { tokenManager.getRefreshTokenSync() }
            if (refreshToken.isNullOrBlank()) {
                runBlocking { tokenManager.clearTokens() }
                return null
            }

            return try {
                val refreshed = runBlocking {
                    keycloakApiService.refreshToken(
                        clientId = CLIENT_ID,
                        refreshToken = refreshToken
                    )
                }
                val body = refreshed.body()
                if (refreshed.isSuccessful && body != null && body.accessToken.isNotBlank()) {
                    val nextRefresh = body.refreshToken?.takeIf { it.isNotBlank() } ?: refreshToken
                    runBlocking { tokenManager.saveTokens(body.accessToken, nextRefresh) }
                    response.request.newBuilder()
                        .header("Authorization", "Bearer ${body.accessToken}")
                        .build()
                } else {
                    Log.w("TokenAuthenticator", "Refresh failed with code=${refreshed.code()}, clearing tokens")
                    runBlocking { tokenManager.clearTokens() }
                    null
                }
            } catch (e: Exception) {
                Log.e("TokenAuthenticator", "Token refresh exception", e)
                null
            }
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }

    companion object {
        const val CLIENT_ID = "az-anten-ui"
    }
}
