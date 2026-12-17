package ir.azanten.app.data.remote.dto

import com.google.gson.annotations.SerializedName

data class AzPagedResponse<T>(
    val content: List<T> = emptyList(),
    val page: AzPageMetadata? = null
)

data class AzPageMetadata(
    val size: Int = 0,
    val number: Int = 0,
    val totalElements: Long = 0L,
    val totalPages: Int = 1
)

data class AzGenreDto(
    val id: Long = 0L,
    val name: String = "",
    val slug: String? = null
)

data class AzLanguageDto(
    val id: Long = 0L,
    val name: String = ""
)

data class AzTagDto(
    val id: Long = 0L,
    val name: String = ""
)

data class AzCategoryDto(
    val id: Long = 0L,
    val name: String = "",
    val slug: String? = null,
    val description: String? = null,
    val order: Int? = null
)

data class AzVideoFileDto(
    val id: Long = 0L,
    val urlType: String? = null,        // VOD_PATH, ENCODED_VOD, IFRAME, TRAILER, etc.
    val url: String? = null,
    val playbackFormat: String? = null, // HLS, MP4
    @SerializedName("isLaunched")
    val isLaunched: Boolean = false,
    val label: String? = null
)

data class AzSlideDto(
    val id: Long = 0L,
    val title: String = "",
    val slug: String? = null,
    val description: String? = null,
    val descriptionTr: String? = null,
    val cover: String? = null,
    val banner: String? = null,
    val bannerMobile: String? = null,
    val bannerTablet: String? = null,
    val bannerTv: String? = null,
    val image: String? = null,
    val imageDetail: String? = null,
    val imageTv: String? = null,
    val imdbRating: Double? = null,
    val ageClass: String? = null,
    val order: Int? = null,
    val special: Boolean? = false,
    val genres: List<AzGenreDto> = emptyList(),
    val durationInMinutes: Long? = null,
    val mediaType: String? = null       // MOVIE, SERIES, LIVE
)

data class AzCategoryMediaDto(
    val id: Long = 0L,
    val title: String = "",
    val description: String? = null,
    val descriptionTr: String? = null,
    val slug: String = "",
    val cover: String? = null,
    val banner: String? = null,
    val bannerMobile: String? = null,
    val bannerTablet: String? = null,
    val bannerTv: String? = null,
    val image: String? = null,
    val imageDetail: String? = null,
    val imageTv: String? = null,
    val imdbRating: Double? = null,
    val displayIndex: Double? = null,
    val genres: List<AzGenreDto> = emptyList(),
    val durationInMinutes: Long? = null,
    val ageClass: String? = null,
    val mediaType: String? = null
)

data class AzMovieDto(
    val id: Long = 0L,
    val slug: String = "",
    val title: String = "",
    val subTitle: String? = null,
    val image: String? = null,
    val imageDetail: String? = null,
    val imageTv: String? = null,
    val banner: String? = null,
    val bannerMobile: String? = null,
    val bannerTablet: String? = null,
    val bannerTv: String? = null,
    val about: String? = null,
    val description: String? = null,
    val descriptionTr: String? = null,
    val canAccess: Boolean? = null,
    val status: String? = null,         // PUBLISHED, COMING_SOON, etc.
    val releaseDate: Int? = null,
    val country: String? = null,
    val durationInMinutes: Long? = null,
    val imdbRating: Double? = null,
    val displayIndex: Double? = null,
    val viewCount: Long? = null,
    val completedCount: Long? = null,
    val ageClass: String? = null,
    val videoFiles: List<AzVideoFileDto> = emptyList(),
    val trailers: List<AzVideoFileDto> = emptyList(),
    val trailerUrl: String? = null,
    val genres: List<AzGenreDto> = emptyList(),
    val categories: List<AzCategoryDto> = emptyList(),
    val tags: List<AzTagDto> = emptyList(),
    val languages: List<AzLanguageDto> = emptyList()
)

data class AzEpisodeDto(
    val id: Long = 0L,
    val seasonId: Long? = null,
    val title: String = "",
    val description: String? = null,
    val episodeNumber: Int? = null,
    val releaseDate: Int? = null,
    val durationInMinutes: Long? = null,
    val viewCount: Long? = null,
    val completedCount: Long? = null,
    val status: String? = null,
    val videoFiles: List<AzVideoFileDto> = emptyList()
)

data class AzSeasonDto(
    val id: Long = 0L,
    val seriesId: Long? = null,
    val title: String = "",
    val description: String? = null,
    val seasonNumber: Int? = null,
    val status: String? = null,
    val episodeCount: Long? = null,
    val episodes: List<AzEpisodeDto> = emptyList()
)

data class AzSeriesDto(
    val id: Long = 0L,
    val slug: String = "",
    val title: String = "",
    val subTitle: String? = null,
    val image: String? = null,
    val imageDetail: String? = null,
    val imageTv: String? = null,
    val banner: String? = null,
    val bannerMobile: String? = null,
    val bannerTablet: String? = null,
    val bannerTv: String? = null,
    val description: String? = null,
    val descriptionTr: String? = null,
    val about: String? = null,
    val status: String? = null,
    val releaseDate: Int? = null,
    val country: String? = null,
    val imdbRating: Double? = null,
    val displayIndex: Double? = null,
    val ageClass: String? = null,
    val seasonCount: Long? = null,
    val viewCount: Long? = null,
    val completedCount: Long? = null,
    val genres: List<AzGenreDto> = emptyList(),
    val seasons: List<AzSeasonDto> = emptyList(),
    val trailers: List<AzVideoFileDto> = emptyList(),
    val trailerUrl: String? = null,
    val categories: List<AzCategoryDto> = emptyList(),
    val tags: List<AzTagDto> = emptyList(),
    val languages: List<AzLanguageDto> = emptyList()
)

data class AzLiveDto(
    val id: Long = 0L,
    val title: String = "",
    val slug: String = "",
    val description: String? = null,
    val descriptionTr: String? = null,
    val startTime: Long? = null,
    val displayIndex: Double? = null,
    val categories: List<AzCategoryDto> = emptyList(),
    val state: String? = null,          // UPCOMING, LIVE, ENDED
    val hlsStreamUrl: String? = null,
    val iframeCode: String? = null,
    val image: String? = null,
    val imageDetail: String? = null,
    val imageTv: String? = null,
    val banner: String? = null,
    val bannerMobile: String? = null,
    val bannerTablet: String? = null,
    val bannerTv: String? = null,
    val ageClass: String? = null,
    val publiclyAvailable: Boolean? = null,
    val mediaType: String? = null
)

// ─── Referrals / Customer Club ─────────────────────────────────────────────────

data class ReferralMeDto(
    val referralCode: String = "",
    val shareUrl: String = "",
    val totalClicks: Long = 0L,
    val totalInvites: Long = 0L,
    val qualifiedInvites: Long = 0L,
    val missions: List<ReferralMissionDto> = emptyList()
)

data class ReferralMissionDto(
    val id: Long = 0L,
    val missionKey: String? = null,
    val title: String = "",
    val description: String? = null,
    val requiredInvites: Int = 1,
    val rewardDurationDays: Int = 0,
    val rewardTier: String? = null,
    val currentCount: Int = 0,
    val isCompleted: Boolean = false,
    val isRewardClaimed: Boolean = false
)

data class ReferralClaimResponseDto(
    val success: Boolean = false,
    val message: String? = null,
    val missionTitle: String? = null,
    val rewardedDays: Int = 0,
    val subscriptionEndDate: Long? = null
)

// ─── Subscriptions ─────────────────────────────────────────────────────────────

data class AzSubscriptionMeDto(
    val id: Long? = null,
    val tier: String? = null,
    val startDate: Long? = null,
    val endDate: Long? = null,
    val status: String? = null,
    val subscribed: Boolean = false,
    val subscriptionRequired: Boolean = false,
    val invoices: List<AzInvoiceItemDto> = emptyList(),
    val tiers: List<AzTierPricingDto> = emptyList()
)

data class AzInvoiceItemDto(
    val id: Long = 0L,
    val invoiceNo: String = "",
    val amount: Long = 0L,
    val itemName: String? = null,
    val status: String? = null
)

data class AzTierPricingDto(
    val tier: String = "",
    val monthlyPrice: Long = 0L,
    val durationMonths: Int = 1,
    val offPercent: Int? = null,
    val effectivePrice: Long = 0L
)

data class AzSubscriptionOrderRequest(
    val tier: String,
    val months: Int,
    val couponCode: String? = null
)

data class AzSubscriptionCheckoutDto(
    val invoiceNo: String? = null,
    val link: String? = null,
    val amount: Long = 0L,
    val orderId: String? = null,
    val subscriptionId: Long? = null
)

// ─── Notifications & Profiles & Enums ──────────────────────────────────────────

data class AzNotificationDto(
    val id: Long = 0L,
    val title: String = "",
    val message: String = "",
    val priority: String? = null,
    val status: String? = null,
    val seen: Boolean = false,
    val createDate: String? = null
)

data class AzProfileDto(
    val id: String = "",
    val name: String = "",
    val ageClass: String = ""
)

data class AzCreateProfileRequest(
    val name: String,
    val ageClass: String
)

data class AzSwitchProfileRequest(
    val profileId: String,
    val otp: String
)

data class AzEnumItemDto(
    val key: String = "",
    val title: String = ""
)

data class AzAppVersionDto(
    val latestVersionCode: Int = 0,
    val latestVersionName: String = "",
    val minSupportedVersionCode: Int = 0,
    val forceUpdate: Boolean = false,
    val channel: String = "direct",
    val platform: String = "mobile",
    val apkUrl: String? = null,
    val storeUrl: String? = null,
    val sha256: String? = null,
    val releaseNotes: String? = null
)

// ─── Unified UI Card Item ──────────────────────────────────────────────────────

enum class AzMediaKind { MOVIE, SERIES, LIVE }

data class AzMediaCardItem(
    val id: Long,
    val slug: String,
    val title: String,
    val subTitle: String? = null,
    val mediaKind: AzMediaKind,
    val posterUrl: String? = null,
    val bannerUrl: String? = null,
    val imdbRating: Double? = null,
    val ageClass: String? = null,
    val status: String? = null,
    val releaseDate: Int? = null,
    val durationInMinutes: Long? = null,
    val genres: List<AzGenreDto> = emptyList(),
    val liveState: String? = null
)
