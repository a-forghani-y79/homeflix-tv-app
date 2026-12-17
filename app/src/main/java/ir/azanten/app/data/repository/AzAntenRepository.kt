package ir.azanten.app.data.repository

import android.content.Context
import android.webkit.CookieManager
import ir.azanten.app.BuildConfig
import ir.azanten.app.data.local.LocalPlaybackEntry
import ir.azanten.app.data.local.PlaybackProgressStore
import ir.azanten.app.data.local.auth.JwtClaims
import ir.azanten.app.data.local.auth.TokenManager
import ir.azanten.app.data.remote.api.AzAntenApiService
import ir.azanten.app.data.remote.api.auth.KeycloakApiService
import ir.azanten.app.data.remote.api.auth.TokenAuthenticator
import ir.azanten.app.data.remote.dto.*
import ir.azanten.app.util.AzImageResolver
import ir.azanten.app.util.AzImageResolver.bannerFor
import ir.azanten.app.util.AzImageResolver.posterFor
import ir.azanten.app.util.DeviceCapabilities
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AzAntenRepository @Inject constructor(
    private val api: AzAntenApiService,
    private val keycloakApi: KeycloakApiService,
    private val tokenManager: TokenManager,
    private val progressStore: PlaybackProgressStore,
    @ApplicationContext private val context: Context
) {

    fun deviceTier(): AzImageResolver.DeviceTier = AzImageResolver.getDeviceTier(context)

    val jwtClaims: Flow<JwtClaims> = tokenManager.jwtClaims

    // ─── Mapping Helpers ───────────────────────────────────────────────────────

    fun AzMovieDto.toCardItem(tier: AzImageResolver.DeviceTier = deviceTier()) = AzMediaCardItem(
        id = id,
        slug = slug.orEmpty(),
        title = title.orEmpty(),
        subTitle = subTitle,
        mediaKind = AzMediaKind.MOVIE,
        posterUrl = posterFor(tier),
        bannerUrl = bannerFor(tier),
        imdbRating = imdbRating,
        ageClass = ageClass,
        status = status,
        releaseDate = releaseDate,
        durationInMinutes = durationInMinutes,
        genres = genres.orEmpty()
    )

    fun AzSeriesDto.toCardItem(tier: AzImageResolver.DeviceTier = deviceTier()) = AzMediaCardItem(
        id = id,
        slug = slug.orEmpty(),
        title = title.orEmpty(),
        subTitle = subTitle,
        mediaKind = AzMediaKind.SERIES,
        posterUrl = posterFor(tier),
        bannerUrl = bannerFor(tier),
        imdbRating = imdbRating,
        ageClass = ageClass,
        status = status,
        releaseDate = releaseDate,
        genres = genres.orEmpty()
    )

    fun AzLiveDto.toCardItem(tier: AzImageResolver.DeviceTier = deviceTier()) = AzMediaCardItem(
        id = id,
        slug = slug.orEmpty(),
        title = title.orEmpty(),
        subTitle = description,
        mediaKind = AzMediaKind.LIVE,
        posterUrl = posterFor(tier),
        bannerUrl = bannerFor(tier),
        ageClass = ageClass,
        liveState = state
    )

    fun AzCategoryMediaDto.toCardItem(tier: AzImageResolver.DeviceTier = deviceTier()): AzMediaCardItem {
        val kind = when (mediaType?.uppercase()) {
            "SERIES" -> AzMediaKind.SERIES
            "LIVE" -> AzMediaKind.LIVE
            else -> AzMediaKind.MOVIE
        }
        return AzMediaCardItem(
            id = id,
            slug = slug.orEmpty(),
            title = title.orEmpty(),
            mediaKind = kind,
            posterUrl = posterFor(tier),
            bannerUrl = bannerFor(tier),
            imdbRating = imdbRating,
            ageClass = ageClass,
            durationInMinutes = durationInMinutes,
            genres = genres.orEmpty()
        )
    }

    // ─── Home & Catalog ────────────────────────────────────────────────────────

    suspend fun getSlides(): Result<List<AzSlideDto>> = safeCall { api.getSlides() }

    suspend fun getCategories(): Result<List<AzCategoryDto>> = safeCallPaged { api.getCategories() }

    suspend fun getCategoryMedia(categoryId: Long): Result<List<AzCategoryMediaDto>> =
        safeCall { api.getCategoryMedia(categoryId) }

    suspend fun getGenres(): Result<List<AzGenreDto>> = safeCallPaged { api.getGenres() }

    suspend fun getLanguages(): Result<List<AzLanguageDto>> = safeCallPaged { api.getLanguages() }

    suspend fun getAgeClasses(): Result<List<AzEnumItemDto>> = safeCall { api.getAgeClasses() }

    suspend fun getMovies(
        page: Int = 0,
        size: Int = 20,
        sort: String = "id",
        direction: String = "DESC",
        search: String? = null,
        genreId: Long? = null,
        languageId: Long? = null,
        categoryId: Long? = null
    ): Result<AzPagedResponse<AzMovieDto>> = safeCall {
        api.getMovies(page, size, sort, direction, search, genreId, languageId, categoryId)
    }

    suspend fun getSeries(
        page: Int = 0,
        size: Int = 20,
        sort: String = "id",
        direction: String = "DESC",
        search: String? = null,
        genreId: Long? = null,
        languageId: Long? = null,
        categoryId: Long? = null
    ): Result<AzPagedResponse<AzSeriesDto>> = safeCall {
        api.getSeries(page, size, sort, direction, search, genreId, languageId, categoryId)
    }

    suspend fun getLives(
        page: Int = 0,
        size: Int = 24,
        sort: String = "id",
        direction: String = "DESC",
        search: String? = null
    ): Result<AzPagedResponse<AzLiveDto>> = safeCall {
        api.getLives(page, size, sort, direction, search)
    }

    // ─── Details & Playback ────────────────────────────────────────────────────

    suspend fun getMovieBySlug(slug: String): Result<AzMovieDto> = safeCall { api.getMovieBySlug(slug) }

    suspend fun getMovieVideoFiles(movieId: Long): Result<List<AzVideoFileDto>> =
        safeCall { api.getMovieVideoFiles(movieId) }

    suspend fun getSeriesBySlug(slug: String): Result<AzSeriesDto> {
        return safeCall { api.getSeriesBySlug(slug) }.map { series ->
            val sortedSeasons = series.seasons.orEmpty()
                .sortedWith(compareBy<AzSeasonDto> { it.seasonNumber ?: Int.MAX_VALUE }.thenBy { it.id })
                .map { season ->
                    season.copy(
                        episodes = season.episodes.orEmpty().sortedWith(
                            compareBy<AzEpisodeDto> { it.episodeNumber ?: Int.MAX_VALUE }.thenBy { it.id }
                        )
                    )
                }
            series.copy(seasons = sortedSeasons)
        }
    }

    suspend fun getEpisodeDetail(seriesSlug: String, seasonId: Long, episodeId: Long): Result<AzEpisodeDto> =
        safeCall { api.getEpisodeDetail(seriesSlug, seasonId, episodeId) }

    suspend fun getEpisodeVideoFiles(
        seriesSlug: String,
        seasonId: Long,
        episodeId: Long
    ): Result<List<AzVideoFileDto>> = safeCall {
        api.getEpisodeVideoFiles(seriesSlug, seasonId, episodeId)
    }

    suspend fun getLiveBySlug(slug: String): Result<AzLiveDto> = safeCall { api.getLiveBySlug(slug) }

    fun pickBestVideoFile(videoFiles: List<AzVideoFileDto>): AzVideoFileDto? {
        if (videoFiles.isEmpty()) return null
        val allowed = setOf("VOD_PATH", "ENCODED_VOD", "IFRAME")
        return videoFiles.firstOrNull { it.isLaunched && !it.url.isNullOrBlank() && it.urlType in allowed }
            ?: videoFiles.firstOrNull { !it.url.isNullOrBlank() && it.urlType in allowed }
            ?: videoFiles.firstOrNull { !it.url.isNullOrBlank() && it.urlType != "TRAILER" }
    }

    suspend fun completeMovie(movieId: Long, token: String) {
        runCatching { api.completeMovie(movieId, token) }
    }

    suspend fun completeEpisode(seriesId: Long, seasonId: Long, episodeId: Long, token: String) {
        runCatching { api.completeEpisode(seriesId, seasonId, episodeId, token) }
    }

    // ─── Saved / My List ───────────────────────────────────────────────────────

    suspend fun getSavedMovies(): Result<List<AzMovieDto>> = safeCall { api.getSavedMovies() }

    suspend fun saveMovie(movieId: Long): Result<Unit> = safeCallUnit { api.saveMovie(movieId) }

    suspend fun removeSavedMovie(movieId: Long): Result<Unit> = safeCallUnit { api.removeSavedMovie(movieId) }

    suspend fun getSavedSeries(): Result<List<AzSeriesDto>> = safeCall { api.getSavedSeries() }

    suspend fun saveSeries(seriesId: Long): Result<Unit> = safeCallUnit { api.saveSeries(seriesId) }

    suspend fun removeSavedSeries(seriesId: Long): Result<Unit> = safeCallUnit { api.removeSavedSeries(seriesId) }

    suspend fun getSavedLiveSlugs(): Set<String> = progressStore.getSavedLiveSlugs()

    suspend fun toggleSavedLive(slug: String): Boolean = progressStore.toggleSavedLive(slug)

    // ─── Subscriptions & Club ──────────────────────────────────────────────────

    suspend fun getMySubscription(): Result<AzSubscriptionMeDto> = safeCall { api.getMySubscription() }

    suspend fun createSubscriptionOrder(
        tier: String,
        months: Int,
        couponCode: String?
    ): Result<AzSubscriptionCheckoutDto> = safeCall {
        api.createSubscriptionOrder(AzSubscriptionOrderRequest(tier, months, couponCode?.takeIf { it.isNotBlank() }))
    }

    suspend fun getMyReferral(): Result<ReferralMeDto> = safeCall { api.getMyReferral() }

    suspend fun claimMissionReward(missionId: Long): Result<ReferralClaimResponseDto> =
        safeCall { api.claimMissionReward(missionId) }

    // ─── Notifications ─────────────────────────────────────────────────────────

    suspend fun getNotifications(page: Int = 0, size: Int = 40): Result<AzPagedResponse<AzNotificationDto>> =
        safeCall { api.getNotifications(page, size) }

    suspend fun getUnreadNotificationsCount(): Result<Long> = safeCall { api.getUnreadNotificationsCount() }

    suspend fun markNotificationSeen(id: Long): Result<Unit> = safeCallUnit { api.markNotificationSeen(id) }

    suspend fun markAllNotificationsSeen(): Result<Unit> = safeCallUnit { api.markAllNotificationsSeen() }

    // ─── Profiles & Session ────────────────────────────────────────────────────

    suspend fun getUserProfiles(): Result<List<AzProfileDto>> = safeCall { api.getUserProfiles() }

    suspend fun sendProfileChangeOtp(): Result<Unit> = safeCallUnit { api.sendProfileChangeOtp() }

    suspend fun switchProfile(profileId: String, otp: String): Result<Unit> {
        val res = safeCallUnit { api.switchProfile(AzSwitchProfileRequest(profileId, otp)) }
        if (res.isSuccess) {
            forceRefreshAccessToken()
        }
        return res
    }

    suspend fun createProfile(name: String, ageClass: String): Result<Unit> =
        safeCallUnit { api.createProfile(AzCreateProfileRequest(name, ageClass)) }

    suspend fun forceRefreshAccessToken(): Boolean {
        val refresh = tokenManager.getRefreshTokenSync() ?: return false
        if (refresh.isBlank()) return false
        return try {
            val res = keycloakApi.refreshToken(
                clientId = TokenAuthenticator.CLIENT_ID,
                refreshToken = refresh
            )
            val body = res.body()
            if (res.isSuccessful && body != null && body.accessToken.isNotBlank()) {
                tokenManager.saveTokens(
                    accessToken = body.accessToken,
                    refreshToken = body.refreshToken?.takeIf { it.isNotBlank() } ?: refresh
                )
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun logout() {
        tokenManager.clearTokens()
        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        }
    }

    // ─── App Version / Update ──────────────────────────────────────────────────

    suspend fun checkAppUpdate(): Result<AzAppVersionDto> {
        val platform = if (DeviceCapabilities.isTv(context)) "tv" else "mobile"
        return safeCall { api.getAppVersion(BuildConfig.STORE_CHANNEL, platform) }
    }

    // ─── Local Playback Progress ───────────────────────────────────────────────

    suspend fun saveLocalProgress(entry: LocalPlaybackEntry) = progressStore.saveProgress(entry)

    suspend fun getLocalProgress(key: String): LocalPlaybackEntry? = progressStore.getProgress(key)

    suspend fun getContinueWatching(limit: Int = 15): List<LocalPlaybackEntry> =
        progressStore.getContinueWatching(limit)

    // ─── Network Call Helpers ──────────────────────────────────────────────────

    private inline fun <T> safeCall(block: () -> retrofit2.Response<T>): Result<T> {
        return try {
            val response = block()
            val body = response.body()
            if (response.isSuccessful && body != null) {
                Result.success(body)
            } else {
                Result.failure(Exception("خطای سرور (${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private inline fun <T> safeCallPaged(block: () -> retrofit2.Response<AzPagedResponse<T>>): Result<List<T>> {
        return safeCall(block).map { it.content }
    }

    private inline fun safeCallUnit(block: () -> retrofit2.Response<Unit>): Result<Unit> {
        return try {
            val response = block()
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("خطای سرور (${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
