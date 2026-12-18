package ir.azanten.app.presentation.update

import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.IntentCompat
import androidx.core.content.pm.PackageInfoCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.azanten.app.BuildConfig
import ir.azanten.app.data.remote.dto.AzAppVersionDto
import ir.azanten.app.data.repository.AzAntenRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import javax.inject.Inject

data class AppUpdateUiState(
    val startupCheckCompleted: Boolean = false,
    val startupProceeded: Boolean = false,
    val isChecking: Boolean = false,
    val availableUpdate: AzAppVersionDto? = null,
    val isForced: Boolean = false,
    val isDownloading: Boolean = false,
    val isInstalling: Boolean = false,
    val downloadProgress: Int? = null,
    val installStatusMessage: String? = null,
    val needsInstallPermission: Boolean = false,
    val permissionSettingsUnavailable: Boolean = false,
    val pendingInstallApkPath: String? = null,
    val errorMessage: String? = null,
    val upToDateMessage: String? = null,
    val dismissed: Boolean = false
)

sealed class AppUpdateEvent {
    data class LaunchInstaller(val intent: Intent) : AppUpdateEvent()
    data class OpenPermissionSettings(val intents: List<Intent>) : AppUpdateEvent()
}

@HiltViewModel
class AppUpdateViewModel @Inject constructor(
    private val repository: AzAntenRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(AppUpdateUiState())
    val uiState: StateFlow<AppUpdateUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<AppUpdateEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<AppUpdateEvent> = _events.asSharedFlow()

    private var hasCheckedStartup = false
    private var downloadJob: Job? = null
    private var waitingPermissionForDownload = false
    private var receiverRegistered = false

    private val installAction = "${context.packageName}.ACTION_APK_INSTALL_COMMIT"

    private val installReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            if (intent.action != installAction) return
            when (val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, Int.MIN_VALUE)) {
                PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                    val confirmIntent = IntentCompat.getParcelableExtra(
                        intent,
                        Intent.EXTRA_INTENT,
                        Intent::class.java
                    )
                    if (confirmIntent != null) {
                        val safeConfirm = Intent(confirmIntent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        _uiState.update {
                            it.copy(
                                isInstalling = true,
                                installStatusMessage = "لطفاً در پنجره سیستم گزینه نصب/به‌روزرسانی را تایید کنید.",
                                errorMessage = null
                            )
                        }
                        _events.tryEmit(AppUpdateEvent.LaunchInstaller(safeConfirm))
                    } else {
                        _uiState.update {
                            it.copy(
                                isInstalling = false,
                                installStatusMessage = null,
                                errorMessage = "پنجره تایید نصب باز نشد. از مرورگر یا کد QR استفاده کنید."
                            )
                        }
                    }
                }
                PackageInstaller.STATUS_SUCCESS -> {
                    _uiState.update {
                        it.copy(
                            isInstalling = false,
                            installStatusMessage = "نسخه جدید با موفقیت نصب شد!",
                            errorMessage = null
                        )
                    }
                }
                PackageInstaller.STATUS_FAILURE_ABORTED -> {
                    _uiState.update {
                        it.copy(
                            isInstalling = false,
                            installStatusMessage = null,
                            errorMessage = "نصب نسخه جدید لغو شد. برای نصب دوباره تلاش کنید."
                        )
                    }
                }
                PackageInstaller.STATUS_FAILURE_CONFLICT -> {
                    _uiState.update {
                        it.copy(
                            isInstalling = false,
                            installStatusMessage = null,
                            errorMessage = "تضاد بسته یا امضا با نسخه فعلی. لطفاً ابتدا نسخه جدید را با مرورگر/QR دریافت و نصب کنید."
                        )
                    }
                }
                PackageInstaller.STATUS_FAILURE_STORAGE -> {
                    _uiState.update {
                        it.copy(
                            isInstalling = false,
                            installStatusMessage = null,
                            errorMessage = "فضای ذخیره‌سازی دستگاه برای نصب کافی نیست."
                        )
                    }
                }
                PackageInstaller.STATUS_FAILURE_BLOCKED,
                PackageInstaller.STATUS_FAILURE_INCOMPATIBLE,
                PackageInstaller.STATUS_FAILURE_INVALID,
                PackageInstaller.STATUS_FAILURE -> {
                    val detail = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
                    val extra = if (!detail.isNullOrBlank()) " ($detail)" else ""
                    _uiState.update {
                        it.copy(
                            isInstalling = false,
                            installStatusMessage = null,
                            errorMessage = "نصب خودکار انجام نشد$extra. لطفاً با دکمه مرورگر یا کد QR نصب کنید."
                        )
                    }
                }
                else -> Unit
            }
        }
    }

    private val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .build()
    }

    override fun onCleared() {
        super.onCleared()
        if (receiverRegistered) {
            runCatching { context.unregisterReceiver(installReceiver) }
            receiverRegistered = false
        }
    }

    fun runStartupCheck() {
        if (hasCheckedStartup) return
        hasCheckedStartup = true

        viewModelScope.launch {
            _uiState.update { it.copy(isChecking = true, errorMessage = null) }

            val result = withTimeoutOrNull(6000L) {
                repository.checkAppUpdate()
            }

            if (result == null) {
                _uiState.update {
                    it.copy(
                        isChecking = false,
                        startupCheckCompleted = true,
                        startupProceeded = true
                    )
                }
                return@launch
            }

            result.onSuccess { info ->
                val incompatible = BuildConfig.VERSION_CODE < info.minSupportedVersionCode
                val hasNewer = info.latestVersionCode > BuildConfig.VERSION_CODE
                if (hasNewer || incompatible) {
                    val forced = info.forceUpdate || incompatible
                    _uiState.update {
                        it.copy(
                            isChecking = false,
                            startupCheckCompleted = true,
                            startupProceeded = false,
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
                            startupCheckCompleted = true,
                            startupProceeded = true,
                            availableUpdate = null
                        )
                    }
                }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isChecking = false,
                        startupCheckCompleted = true,
                        startupProceeded = true
                    )
                }
            }
        }
    }

    fun proceedFromSplash() {
        if (_uiState.value.isForced) return
        downloadJob?.cancel()
        _uiState.update {
            it.copy(
                startupProceeded = true,
                dismissed = true,
                isDownloading = false,
                isInstalling = false,
                downloadProgress = null,
                installStatusMessage = null,
                needsInstallPermission = false,
                errorMessage = null
            )
        }
    }

    fun checkForUpdate(manual: Boolean = false) {
        if (_uiState.value.isChecking || _uiState.value.isDownloading || _uiState.value.isInstalling) return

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
                val incompatible = BuildConfig.VERSION_CODE < info.minSupportedVersionCode
                val hasNewer = info.latestVersionCode > BuildConfig.VERSION_CODE
                if (hasNewer || incompatible) {
                    val forced = info.forceUpdate || incompatible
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
                isInstalling = false,
                downloadProgress = null,
                installStatusMessage = null,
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

    fun buildPermissionFallbackIntents(): List<Intent> {
        val pkgUri = Uri.parse("package:${context.packageName}")
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            listOf(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, pkgUri),
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES),
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri),
                Intent(Settings.ACTION_SECURITY_SETTINGS)
            )
        } else {
            listOf(
                Intent(Settings.ACTION_SECURITY_SETTINGS),
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri)
            )
        }
    }

    fun openInstallPermissionShortcut() {
        waitingPermissionForDownload = true
        _uiState.update {
            it.copy(
                needsInstallPermission = true,
                permissionSettingsUnavailable = false,
                errorMessage = null
            )
        }
        _events.tryEmit(AppUpdateEvent.OpenPermissionSettings(buildPermissionFallbackIntents()))
    }

    fun onPermissionSettingsLaunchFailed() {
        _uiState.update {
            it.copy(
                needsInstallPermission = true,
                permissionSettingsUnavailable = true,
                errorMessage = "این تلویزیون اجازه باز کردن تنظیمات نصب را نمی‌دهد. لطفاً کد QR یا مرورگر را امتحان کنید."
            )
        }
    }

    fun onPermissionSettingsReturned() {
        if (!waitingPermissionForDownload) return
        if (canRequestPackageInstalls()) {
            waitingPermissionForDownload = false
            _uiState.update {
                it.copy(
                    needsInstallPermission = false,
                    permissionSettingsUnavailable = false,
                    errorMessage = null
                )
            }
            val expectedCode = _uiState.value.availableUpdate?.latestVersionCode?.toLong()
            val readyApk = _uiState.value.pendingInstallApkPath
            if (readyApk != null && File(readyApk).exists() &&
                runCatching { verifyApkArchive(File(readyApk), expectedCode) }.isSuccess
            ) {
                viewModelScope.launch { commitApkInstallation(File(readyApk)) }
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
            openInstallPermissionShortcut()
            return
        }

        if (_uiState.value.isDownloading || _uiState.value.isInstalling) return

        val cachedPath = _uiState.value.pendingInstallApkPath
        if (cachedPath != null) {
            val cachedFile = File(cachedPath)
            if (cachedFile.exists() &&
                runCatching { verifyApkArchive(cachedFile, info.latestVersionCode.toLong()) }.isSuccess
            ) {
                viewModelScope.launch { commitApkInstallation(cachedFile) }
                return
            }
        }

        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloading = true,
                    isInstalling = false,
                    downloadProgress = 0,
                    installStatusMessage = null,
                    needsInstallPermission = false,
                    permissionSettingsUnavailable = false,
                    errorMessage = null
                )
            }

            try {
                val apkFile = downloadAndVerifyApk(apkUrl, info.latestVersionCode, info.sha256)
                verifyApkArchive(apkFile, info.latestVersionCode.toLong())
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        downloadProgress = 100,
                        pendingInstallApkPath = apkFile.absolutePath
                    )
                }
                commitApkInstallation(apkFile)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        isInstalling = false,
                        downloadProgress = null,
                        installStatusMessage = null,
                        pendingInstallApkPath = null,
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
        val updatesDir = File(context.filesDir, "updates").apply { mkdirs() }
        updatesDir.listFiles()?.forEach { existing ->
            if (existing.isFile) existing.delete()
        }

        val targetFile = File(updatesDir, "azanten-v$versionCode.apk")
        val tempFile = File(updatesDir, "azanten-v$versionCode.apk.part")

        val request = Request.Builder()
            .url(url)
            .header("Cache-Control", "no-cache")
            .get()
            .build()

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

    private fun verifyApkArchive(apkFile: File, expectedVersionCode: Long?) {
        val archiveInfo = context.packageManager.getPackageArchiveInfo(apkFile.absolutePath, 0)
        if (archiveInfo == null) {
            apkFile.delete()
            throw IllegalStateException("فایل دریافت‌شده یک بسته نصبی معتبر نیست.")
        }
        if (archiveInfo.packageName != context.packageName) {
            apkFile.delete()
            throw IllegalStateException("شناسه پکیج فایل نصب (${archiveInfo.packageName}) با این برنامه مطابقت ندارد.")
        }
        val archiveVersionCode = PackageInfoCompat.getLongVersionCode(archiveInfo)
        if (archiveVersionCode <= BuildConfig.VERSION_CODE.toLong()) {
            apkFile.delete()
            val verLabel = archiveInfo.versionName ?: archiveVersionCode.toString()
            throw IllegalStateException(
                "فایل دریافت‌شده مربوط به نسخه قدیمی یا مشابه (v$verLabel / کد $archiveVersionCode) است و نصب نشد."
            )
        }
        if (expectedVersionCode != null && archiveVersionCode < expectedVersionCode) {
            apkFile.delete()
            val verLabel = archiveInfo.versionName ?: archiveVersionCode.toString()
            throw IllegalStateException(
                "نسخه داخل فایل (v$verLabel) از نسخه اعلام‌شده سرور قدیمی‌تر است."
            )
        }
    }

    private fun ensureInstallReceiverRegistered() {
        if (receiverRegistered) return
        ContextCompat.registerReceiver(
            context,
            installReceiver,
            IntentFilter(installAction),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        receiverRegistered = true
    }

    private suspend fun commitApkInstallation(apkFile: File) {
        _uiState.update {
            it.copy(
                isInstalling = true,
                installStatusMessage = "در حال آماده‌سازی نصب نسخه جدید...",
                errorMessage = null
            )
        }

        val sessionError = withContext(Dispatchers.IO) {
            runCatching {
                ensureInstallReceiverRegistered()
                val installer = context.packageManager.packageInstaller
                val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                    setAppPackageName(context.packageName)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                    }
                }
                val sessionId = installer.createSession(params)
                installer.openSession(sessionId).use { session ->
                    apkFile.inputStream().use { input ->
                        session.openWrite("base.apk", 0, apkFile.length()).use { output ->
                            input.copyTo(output, bufferSize = 32 * 1024)
                            session.fsync(output)
                        }
                    }

                    val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
                    val callbackIntent = Intent(installAction).setPackage(context.packageName)
                    val pendingIntent = PendingIntent.getBroadcast(
                        context,
                        sessionId,
                        callbackIntent,
                        flags
                    )
                    session.commit(pendingIntent.intentSender)
                }
            }.exceptionOrNull()
        }

        if (sessionError != null) {
            _uiState.update {
                it.copy(
                    isInstalling = false,
                    installStatusMessage = null
                )
            }
            emitActionViewInstaller(apkFile)
        }
    }

    private fun emitActionViewInstaller(apkFile: File) {
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            // Launch outside MainActivity's singleTask stack so self-update teardown does not cancel PackageInstaller.
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            _events.tryEmit(AppUpdateEvent.LaunchInstaller(intent))
        } catch (_: Exception) {
            _uiState.update {
                it.copy(errorMessage = "اجرای نصب‌کننده روی این دستگاه ممکن نشد. از کد QR یا مرورگر استفاده کنید.")
            }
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
                    ?: "https://azanten.ir/download"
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
            } catch (_: Exception) {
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
