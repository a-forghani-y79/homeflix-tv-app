package ir.azanten.app.presentation.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.azanten.app.BuildConfig
import ir.azanten.app.data.remote.dto.AzAppVersionDto
import ir.azanten.app.data.repository.AzAntenRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import javax.inject.Inject

data class AppUpdateUiState(
    val isChecking: Boolean = false,
    val availableUpdate: AzAppVersionDto? = null,
    val isForced: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Int? = null,
    val needsInstallPermission: Boolean = false,
    val pendingInstallApkPath: String? = null,
    val errorMessage: String? = null,
    val upToDateMessage: String? = null,
    val dismissed: Boolean = false
)

@HiltViewModel
class AppUpdateViewModel @Inject constructor(
    private val repository: AzAntenRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(AppUpdateUiState())
    val uiState: StateFlow<AppUpdateUiState> = _uiState.asStateFlow()

    private var hasCheckedStartup = false
    private var downloadJob: Job? = null
    private var waitingPermissionForDownload = false

    private val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .build()
    }

    fun checkOnStartup() {
        if (hasCheckedStartup) return
        hasCheckedStartup = true
        checkForUpdate(manual = false)
    }

    fun checkForUpdate(manual: Boolean = false) {
        if (_uiState.value.isChecking || _uiState.value.isDownloading) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isChecking = manual,
                    errorMessage = null,
                    upToDateMessage = null
                )
            }

            val result = repository.checkAppUpdate()
            result.onSuccess { info ->
                val hasNewer = info.latestVersionCode > BuildConfig.VERSION_CODE
                if (hasNewer) {
                    val forced = info.forceUpdate || BuildConfig.VERSION_CODE < info.minSupportedVersionCode
                    _uiState.update {
                        it.copy(
                            isChecking = false,
                            availableUpdate = info,
                            isForced = forced,
                            dismissed = false,
                            errorMessage = null
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isChecking = false,
                            availableUpdate = null,
                            upToDateMessage = if (manual) {
                                "شما از آخرین نسخه (${BuildConfig.VERSION_NAME}) استفاده می‌کنید."
                            } else null
                        )
                    }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isChecking = false,
                        errorMessage = if (manual) (err.message ?: "خطا در بررسی نسخه جدید") else null
                    )
                }
            }
        }
    }

    fun dismissDialog() {
        if (_uiState.value.isForced) return
        downloadJob?.cancel()
        _uiState.update {
            it.copy(
                dismissed = true,
                isDownloading = false,
                downloadProgress = null,
                needsInstallPermission = false,
                errorMessage = null
            )
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(upToDateMessage = null, errorMessage = null) }
    }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun buildUnknownSourcesIntent(): Intent {
        waitingPermissionForDownload = true
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun onPermissionSettingsReturned() {
        if (!waitingPermissionForDownload) return
        if (canRequestPackageInstalls()) {
            waitingPermissionForDownload = false
            _uiState.update { it.copy(needsInstallPermission = false, errorMessage = null) }
            val readyApk = _uiState.value.pendingInstallApkPath
            if (readyApk != null && File(readyApk).exists()) {
                launchApkInstaller(File(readyApk))
            } else {
                startDirectDownload()
            }
        }
    }

    fun startDirectDownload() {
        val info = _uiState.value.availableUpdate ?: return
        val apkUrl = info.apkUrl?.takeIf { it.isNotBlank() } ?: info.storeUrl?.takeIf { it.isNotBlank() }
        if (apkUrl == null) {
            _uiState.update { it.copy(errorMessage = "لینک دانلود نسخه جدید تنظیم نشده است.") }
            return
        }

        if (!canRequestPackageInstalls()) {
            waitingPermissionForDownload = true
            _uiState.update { it.copy(needsInstallPermission = true, errorMessage = null) }
            return
        }

        if (_uiState.value.isDownloading) return

        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloading = true,
                    downloadProgress = 0,
                    needsInstallPermission = false,
                    errorMessage = null
                )
            }

            try {
                val apkFile = downloadAndVerifyApk(apkUrl, info.latestVersionCode, info.sha256)
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        downloadProgress = 100,
                        pendingInstallApkPath = apkFile.absolutePath
                    )
                }
                launchApkInstaller(apkFile)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        downloadProgress = null,
                        errorMessage = e.message ?: "خطا در دانلود فایل به‌روزرسانی."
                    )
                }
            }
        }
    }

    private suspend fun downloadAndVerifyApk(
        url: String,
        versionCode: Int,
        expectedSha256: String?
    ): File = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        updatesDir.listFiles()?.forEach { existing ->
            if (existing.isFile) existing.delete()
        }

        val targetFile = File(updatesDir, "azanten-v$versionCode.apk")
        val tempFile = File(updatesDir, "azanten-v$versionCode.apk.part")

        val request = Request.Builder().url(url).get().build()
        downloadClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("خطا در دریافت فایل نصب (کد ${response.code})")
            }
            val body = response.body ?: throw IllegalStateException("پاسخ دانلود خالی است.")
            val totalBytes = body.contentLength()
            val digest = MessageDigest.getInstance("SHA-256")
            var downloadedBytes = 0L
            var lastReportedPct = -1

            body.byteStream().use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        downloadedBytes += read
                        if (totalBytes > 0L) {
                            val pct = ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 99)
                            if (pct != lastReportedPct) {
                                lastReportedPct = pct
                                _uiState.update { it.copy(downloadProgress = pct) }
                            }
                        } else if (lastReportedPct < 0) {
                            lastReportedPct = 0
                            _uiState.update { it.copy(downloadProgress = null) }
                        }
                    }
                }
            }

            if (!expectedSha256.isNullOrBlank()) {
                val actualHex = digest.digest().joinToString("") { "%02x".format(it) }
                if (!actualHex.equals(expectedSha256.trim(), ignoreCase = true)) {
                    tempFile.delete()
                    throw IllegalStateException("فایل دانلود شده با امضای معتبر مطابقت ندارد.")
                }
            }

            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
        }
        targetFile
    }

    fun launchApkInstaller(apkFile: File): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            _uiState.update {
                it.copy(errorMessage = "اجرای نصب‌کننده روی این دستگاه ممکن نشد. از دانلود مرورگر استفاده کنید.")
            }
            false
        }
    }

    fun openStoreOrBrowser(ctx: Context, info: AzAppVersionDto) {
        val pkg = ctx.packageName
        val nativeUri: String?
        val nativePackage: String?
        val fallbackUrl: String

        when (BuildConfig.STORE_CHANNEL) {
            "bazaar" -> {
                nativeUri = "bazaar://details?id=$pkg"
                nativePackage = "com.farsitel.bazaar"
                fallbackUrl = info.storeUrl?.takeIf { it.isNotBlank() } ?: "https://cafebazaar.ir/app/$pkg"
            }
            "myket" -> {
                nativeUri = "myket://details?id=$pkg"
                nativePackage = "ir.mservices.market"
                fallbackUrl = info.storeUrl?.takeIf { it.isNotBlank() } ?: "https://myket.ir/app/$pkg"
            }
            "play" -> {
                nativeUri = "market://details?id=$pkg"
                nativePackage = "com.android.vending"
                fallbackUrl = info.storeUrl?.takeIf { it.isNotBlank() }
                    ?: "https://play.google.com/store/apps/details?id=$pkg"
            }
            else -> {
                nativeUri = null
                nativePackage = null
                fallbackUrl = info.apkUrl?.takeIf { it.isNotBlank() }
                    ?: info.storeUrl?.takeIf { it.isNotBlank() }
                    ?: "https://app.azanten.ir"
            }
        }

        if (nativeUri != null && nativePackage != null) {
            val storeIntent = Intent(Intent.ACTION_VIEW, Uri.parse(nativeUri)).apply {
                setPackage(nativePackage)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                ctx.startActivity(storeIntent)
                return
            } catch (_: ActivityNotFoundException) {
                // Fall back to web store URL below
            } catch (_: Exception) {
                // Fall back to web store URL below
            }
        }

        runCatching {
            ctx.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure {
            _uiState.update { it.copy(errorMessage = "مرورگر یا فروشگاه برای باز کردن لینک پیدا نشد.") }
        }
    }
}
