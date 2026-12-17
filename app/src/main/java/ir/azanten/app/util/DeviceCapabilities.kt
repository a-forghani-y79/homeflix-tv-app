package ir.azanten.app.util

import android.app.ActivityManager
import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration

/**
 * Runtime device capability checks so the app can lighten itself on low-RAM
 * TVs (e.g. 2 GB Sony Android TV): smaller image caches and NO auto-playing
 * background preview videos (the single biggest ongoing cost).
 */
object DeviceCapabilities {

    @Volatile private var cachedLowRam: Boolean? = null

    /** True on constrained TVs — total RAM under ~2.5 GB or OS low-RAM flag. */
    fun isLowRam(context: Context): Boolean {
        cachedLowRam?.let { return it }
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val result = try {
            val mem = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(mem)
            val totalGb = (mem.totalMem.toDouble()) / (1024.0 * 1024.0 * 1024.0)
            (am?.isLowRamDevice == true) || totalGb < 2.5
        } catch (e: Exception) {
            false
        }
        cachedLowRam = result
        return result
    }

    /** Whether ambient background preview videos should auto-play. */
    fun allowBackgroundVideo(context: Context): Boolean = !isLowRam(context)

    /** True if the device is a TV (Leanback feature or UI_MODE_TYPE_TELEVISION). */
    fun isTv(context: Context): Boolean {
        val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        val isTvMode = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
        val hasLeanback = context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
        return isTvMode || hasLeanback
    }

    /** True if the device is a Tablet (sw >= 600dp). */
    fun isTablet(context: Context): Boolean {
        return context.resources.configuration.smallestScreenWidthDp >= 600
    }

    /** True if the device is a Phone (not a TV and not a Tablet). */
    fun isPhone(context: Context): Boolean {
        return !isTv(context) && !isTablet(context)
    }
}
