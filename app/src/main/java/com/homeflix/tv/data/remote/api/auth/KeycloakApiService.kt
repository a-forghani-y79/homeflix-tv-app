package com.homeflix.tv.data.remote.api.auth

import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST

data class DeviceAuthResponse(
    @SerializedName("device_code") val deviceCode: String,
    @SerializedName("user_code") val userCode: String,
    @SerializedName("verification_uri") val verificationUri: String,
    @SerializedName("verification_uri_complete") val verificationUriComplete: String?,
    @SerializedName("expires_in") val expiresIn: Int,
    @SerializedName("interval") val interval: Int
)

data class TokenResponse(
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("refresh_token") val refreshToken: String?,
    @SerializedName("expires_in") val expiresIn: Int,
    @SerializedName("token_type") val tokenType: String,
    @SerializedName("error") val error: String?,
    @SerializedName("error_description") val errorDescription: String?
)

interface KeycloakApiService {
    
    @FormUrlEncoded
    @POST("protocol/openid-connect/auth/device")
    suspend fun getDeviceCode(
        @Field("client_id") clientId: String
    ): Response<DeviceAuthResponse>

    @FormUrlEncoded
    @POST("protocol/openid-connect/token")
    suspend fun pollToken(
        @Field("client_id") clientId: String,
        @Field("grant_type") grantType: String = "urn:ietf:params:oauth:grant-type:device_code",
        @Field("device_code") deviceCode: String
    ): Response<TokenResponse>
}
