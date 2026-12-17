package ir.azanten.app.data.remote.api

import ir.azanten.app.data.remote.dto.*
import retrofit2.Response
import retrofit2.http.*

/**
 * Canonical Az-Anten API aligned 1:1 with app.azanten.ir (src/helpers/endPoints.js)
 * and az-anten-api controllers (/ui, /user, /api/v1/vod).
 */
interface AzAntenApiService {

    // ─── Home & Catalog (/ui/**) ───────────────────────────────────────────────

    @GET("ui/slides")
    suspend fun getSlides(): Response<List<AzSlideDto>>

    @GET("ui/categories")
    suspend fun getCategories(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 300,
        @Query("sort") sort: String = "order",
        @Query("direction") direction: String = "ASC",
        @Query("search") search: String = ""
    ): Response<AzPagedResponse<AzCategoryDto>>

    @GET("ui/categories/{id}/media")
    suspend fun getCategoryMedia(@Path("id") categoryId: Long): Response<List<AzCategoryMediaDto>>

    @GET("ui/genres")
    suspend fun getGenres(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 300,
        @Query("sort") sort: String = "name",
        @Query("direction") direction: String = "ASC",
        @Query("search") search: String = ""
    ): Response<AzPagedResponse<AzGenreDto>>

    @GET("ui/languages")
    suspend fun getLanguages(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 300,
        @Query("sort") sort: String = "name",
        @Query("direction") direction: String = "ASC",
        @Query("search") search: String = ""
    ): Response<AzPagedResponse<AzLanguageDto>>

    @GET("ui/enums/age-class")
    suspend fun getAgeClasses(): Response<List<AzEnumItemDto>>

    // ─── Movies ────────────────────────────────────────────────────────────────

    @GET("ui/movies")
    suspend fun getMovies(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20,
        @Query("sort") sort: String = "id",
        @Query("direction") direction: String = "DESC",
        @Query("search") search: String? = null,
        @Query("genreIds") genreIds: Long? = null,
        @Query("languageIds") languageIds: Long? = null,
        @Query("categoryIds") categoryIds: Long? = null
    ): Response<AzPagedResponse<AzMovieDto>>

    @GET("ui/movies/by-slug/{slug}")
    suspend fun getMovieBySlug(@Path("slug") slug: String): Response<AzMovieDto>

    @GET("ui/movies/{movieId}/video-files")
    suspend fun getMovieVideoFiles(@Path("movieId") movieId: Long): Response<List<AzVideoFileDto>>

    // ─── Series & Episodes ─────────────────────────────────────────────────────

    @GET("ui/serieses")
    suspend fun getSeries(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20,
        @Query("sort") sort: String = "id",
        @Query("direction") direction: String = "DESC",
        @Query("search") search: String? = null,
        @Query("genreIds") genreIds: Long? = null,
        @Query("languageIds") languageIds: Long? = null,
        @Query("categoryIds") categoryIds: Long? = null
    ): Response<AzPagedResponse<AzSeriesDto>>

    @GET("ui/serieses/by-slug/{slug}")
    suspend fun getSeriesBySlug(@Path("slug") slug: String): Response<AzSeriesDto>

    @GET("ui/serieses/{seriesSlug}/seasons/{seasonId}/episodes/{episodeId}")
    suspend fun getEpisodeDetail(
        @Path("seriesSlug") seriesSlug: String,
        @Path("seasonId") seasonId: Long,
        @Path("episodeId") episodeId: Long
    ): Response<AzEpisodeDto>

    @GET("ui/serieses/{seriesSlug}/seasons/{seasonId}/episodes/{episodeId}/video-files")
    suspend fun getEpisodeVideoFiles(
        @Path("seriesSlug") seriesSlug: String,
        @Path("seasonId") seasonId: Long,
        @Path("episodeId") episodeId: Long
    ): Response<List<AzVideoFileDto>>

    // ─── Lives ─────────────────────────────────────────────────────────────────

    @GET("ui/lives")
    suspend fun getLives(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 24,
        @Query("sort") sort: String = "id",
        @Query("direction") direction: String = "DESC",
        @Query("search") search: String? = null
    ): Response<AzPagedResponse<AzLiveDto>>

    @GET("ui/lives/{slug}")
    suspend fun getLiveBySlug(@Path("slug") slug: String): Response<AzLiveDto>

    // ─── VOD Completion Tracking ───────────────────────────────────────────────

    @GET("api/v1/vod/movies/{movieId}/complete")
    suspend fun completeMovie(
        @Path("movieId") movieId: Long,
        @Query("token") token: String
    ): Response<Unit>

    @GET("api/v1/vod/series/{seriesId}/seasons/{seasonId}/episodes/{episodeId}/complete")
    suspend fun completeEpisode(
        @Path("seriesId") seriesId: Long,
        @Path("seasonId") seasonId: Long,
        @Path("episodeId") episodeId: Long,
        @Query("token") token: String
    ): Response<Unit>

    // ─── Saved Media (/user/saved/**) ──────────────────────────────────────────

    @GET("user/saved/movies")
    suspend fun getSavedMovies(): Response<List<AzMovieDto>>

    @POST("user/saved/movies/{movieId}")
    suspend fun saveMovie(@Path("movieId") movieId: Long): Response<Unit>

    @DELETE("user/saved/movies/{movieId}")
    suspend fun removeSavedMovie(@Path("movieId") movieId: Long): Response<Unit>

    @GET("user/saved/series")
    suspend fun getSavedSeries(): Response<List<AzSeriesDto>>

    @POST("user/saved/series/{seriesId}")
    suspend fun saveSeries(@Path("seriesId") seriesId: Long): Response<Unit>

    @DELETE("user/saved/series/{seriesId}")
    suspend fun removeSavedSeries(@Path("seriesId") seriesId: Long): Response<Unit>

    // ─── Subscriptions (/user/subscription/**) ─────────────────────────────────

    @GET("user/subscription/me")
    suspend fun getMySubscription(): Response<AzSubscriptionMeDto>

    @POST("user/subscription/order")
    suspend fun createSubscriptionOrder(@Body request: AzSubscriptionOrderRequest): Response<AzSubscriptionCheckoutDto>

    // ─── Club & Referrals (/ui/referral/**) ────────────────────────────────────

    @GET("ui/referral/me")
    suspend fun getMyReferral(): Response<ReferralMeDto>

    @POST("ui/referral/claim/{missionId}")
    suspend fun claimMissionReward(@Path("missionId") missionId: Long): Response<ReferralClaimResponseDto>

    // ─── Notifications (/user/notifications/**) ────────────────────────────────

    @GET("user/notifications")
    suspend fun getNotifications(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 30
    ): Response<AzPagedResponse<AzNotificationDto>>

    @GET("user/notifications/unread-count")
    suspend fun getUnreadNotificationsCount(): Response<Long>

    @PUT("user/notifications/{id}/seen")
    suspend fun markNotificationSeen(@Path("id") id: Long): Response<Unit>

    @PUT("user/notifications/seen-all")
    suspend fun markAllNotificationsSeen(): Response<Unit>

    // ─── Profiles (/user/profiles/**) ──────────────────────────────────────────

    @GET("user/profiles")
    suspend fun getUserProfiles(): Response<List<AzProfileDto>>

    @POST("user/profiles/otp/send")
    suspend fun sendProfileChangeOtp(): Response<Unit>

    @POST("user/profiles/switch")
    suspend fun switchProfile(@Body request: AzSwitchProfileRequest): Response<Unit>

    @POST("user/profiles/create")
    suspend fun createProfile(@Body request: AzCreateProfileRequest): Response<Unit>

    // ─── App Version / OTA Update (/ui/app/version) ────────────────────────────

    @GET("ui/app/version")
    suspend fun getAppVersion(
        @Query("channel") channel: String,
        @Query("platform") platform: String
    ): Response<AzAppVersionDto>
}
