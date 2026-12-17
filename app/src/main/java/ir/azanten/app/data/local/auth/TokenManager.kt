package ir.azanten.app.data.local.auth

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "auth_prefs")

data class JwtClaims(
    val sub: String? = null,
    val name: String? = null,
    val preferredUsername: String? = null,
    val selectedProfileId: String? = null
)

@Singleton
class TokenManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private val ACCESS_TOKEN_KEY = stringPreferencesKey("access_token")
        private val REFRESH_TOKEN_KEY = stringPreferencesKey("refresh_token")
    }

    val getAccessToken: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[ACCESS_TOKEN_KEY]
    }

    val getRefreshToken: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[REFRESH_TOKEN_KEY]
    }

    val jwtClaims: Flow<JwtClaims> = getAccessToken.map { decodeJwtClaims(it) }

    suspend fun getAccessTokenSync(): String? = getAccessToken.firstOrNull()

    suspend fun getRefreshTokenSync(): String? = getRefreshToken.firstOrNull()

    suspend fun saveTokens(accessToken: String, refreshToken: String) {
        context.dataStore.edit { preferences ->
            preferences[ACCESS_TOKEN_KEY] = accessToken
            preferences[REFRESH_TOKEN_KEY] = refreshToken
        }
    }

    suspend fun clearTokens() {
        context.dataStore.edit { preferences ->
            preferences.remove(ACCESS_TOKEN_KEY)
            preferences.remove(REFRESH_TOKEN_KEY)
        }
    }

    fun decodeJwtClaims(token: String?): JwtClaims {
        if (token.isNullOrBlank()) return JwtClaims()
        return try {
            val parts = token.split(".")
            if (parts.size < 2) return JwtClaims()
            val payloadBytes = Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
            val json = JSONObject(String(payloadBytes, Charsets.UTF_8))
            JwtClaims(
                sub = json.optString("sub").takeIf { it.isNotBlank() },
                name = json.optString("name").takeIf { it.isNotBlank() },
                preferredUsername = json.optString("preferred_username").takeIf { it.isNotBlank() },
                selectedProfileId = json.optString("selected_profile_id").takeIf { it.isNotBlank() }
            )
        } catch (_: Exception) {
            JwtClaims()
        }
    }
}
