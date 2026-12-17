package ir.azanten.app.data.remote.api.auth

import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

data class TvCodeResponse(
    @SerializedName("pairing_code") val pairingCode: String,
    @SerializedName("device_secret") val deviceSecret: String,
    @SerializedName("url") val url: String,
    @SerializedName("expires_in") val expiresIn: Int = 300,
    @SerializedName("interval") val interval: Int = 3
)

data class TvPollRequest(
    @SerializedName("pairing_code") val pairingCode: String,
    @SerializedName("device_secret") val deviceSecret: String
)

data class TvPollResponse(
    @SerializedName("status") val status: String, // "PENDING", "AUTHORIZED", "EXPIRED", "CONSUMED"
    @SerializedName("access_token") val accessToken: String? = null,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    @SerializedName("user_id") val userId: String? = null,
    @SerializedName("username") val username: String? = null
)

interface TvAuthApiService {
    @POST("mobile/api/auth/tv/code")
    suspend fun getPairingCode(): Response<TvCodeResponse>

    @POST("mobile/api/auth/tv/poll")
    suspend fun pollPairingStatus(@Body request: TvPollRequest): Response<TvPollResponse>
}
