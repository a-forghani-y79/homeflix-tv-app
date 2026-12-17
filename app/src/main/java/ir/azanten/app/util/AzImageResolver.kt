package ir.azanten.app.util

import android.content.Context
import ir.azanten.app.data.remote.dto.*

/**
 * Resolves device-appropriate poster and banner URLs matching
 * app.azanten.ir/src/composables/useResponsiveBanner.js & MovieCardVertical.vue.
 */
object AzImageResolver {

    enum class DeviceTier { TV, TABLET, PHONE }

    fun getDeviceTier(context: Context): DeviceTier = when {
        DeviceCapabilities.isTv(context) -> DeviceTier.TV
        DeviceCapabilities.isTablet(context) -> DeviceTier.TABLET
        else -> DeviceTier.PHONE
    }

    fun normalizeUrl(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        return if (raw.startsWith("http://") || raw.startsWith("https://")) {
            raw
        } else {
            val base = ApiUtils.getBaseUrl().trimEnd('/')
            val path = if (raw.startsWith("/")) raw else "/$raw"
            "$base$path"
        }
    }

    fun resolveBanner(
        tier: DeviceTier,
        bannerTv: String? = null,
        bannerTablet: String? = null,
        bannerMobile: String? = null,
        cover: String? = null,
        banner: String? = null,
        image: String? = null
    ): String? {
        val desktop = cover ?: banner ?: image
        val chosen = when (tier) {
            DeviceTier.TV -> bannerTv ?: desktop
            DeviceTier.TABLET -> bannerTablet ?: desktop
            DeviceTier.PHONE -> bannerMobile ?: desktop
        }
        return normalizeUrl(chosen)
    }

    fun resolvePoster(
        tier: DeviceTier,
        imageTv: String? = null,
        imageDetail: String? = null,
        image: String? = null,
        banner: String? = null
    ): String? {
        val chosen = when (tier) {
            DeviceTier.TV -> imageTv ?: imageDetail ?: image ?: banner
            DeviceTier.TABLET, DeviceTier.PHONE -> image ?: imageDetail ?: banner
        }
        return normalizeUrl(chosen)
    }

    fun AzSlideDto.bannerFor(tier: DeviceTier) = resolveBanner(
        tier = tier,
        bannerTv = bannerTv,
        bannerTablet = bannerTablet,
        bannerMobile = bannerMobile,
        cover = cover,
        banner = banner,
        image = image
    )

    fun AzMovieDto.bannerFor(tier: DeviceTier) = resolveBanner(
        tier = tier,
        bannerTv = bannerTv,
        bannerTablet = bannerTablet,
        bannerMobile = bannerMobile,
        banner = banner,
        image = image
    )

    fun AzMovieDto.posterFor(tier: DeviceTier) = resolvePoster(
        tier = tier,
        imageTv = imageTv,
        imageDetail = imageDetail,
        image = image,
        banner = banner
    )

    fun AzSeriesDto.bannerFor(tier: DeviceTier) = resolveBanner(
        tier = tier,
        bannerTv = bannerTv,
        bannerTablet = bannerTablet,
        bannerMobile = bannerMobile,
        banner = banner,
        image = image
    )

    fun AzSeriesDto.posterFor(tier: DeviceTier) = resolvePoster(
        tier = tier,
        imageTv = imageTv,
        imageDetail = imageDetail,
        image = image,
        banner = banner
    )

    fun AzLiveDto.bannerFor(tier: DeviceTier) = resolveBanner(
        tier = tier,
        bannerTv = bannerTv,
        bannerTablet = bannerTablet,
        bannerMobile = bannerMobile,
        banner = banner,
        image = image
    )

    fun AzLiveDto.posterFor(tier: DeviceTier) = resolvePoster(
        tier = tier,
        imageTv = imageTv,
        imageDetail = imageDetail,
        image = image,
        banner = banner
    )

    fun AzCategoryMediaDto.bannerFor(tier: DeviceTier) = resolveBanner(
        tier = tier,
        bannerTv = bannerTv,
        bannerTablet = bannerTablet,
        bannerMobile = bannerMobile,
        cover = cover,
        banner = banner,
        image = image
    )

    fun AzCategoryMediaDto.posterFor(tier: DeviceTier) = resolvePoster(
        tier = tier,
        imageTv = imageTv,
        imageDetail = imageDetail,
        image = image,
        banner = banner
    )
}
