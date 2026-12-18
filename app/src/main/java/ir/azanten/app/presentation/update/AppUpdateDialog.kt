package ir.azanten.app.presentation.update

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ir.azanten.app.BuildConfig
import ir.azanten.app.data.remote.dto.AzAppVersionDto
import ir.azanten.app.presentation.components.AzGhostButton
import ir.azanten.app.presentation.components.AzPrimaryButton
import ir.azanten.app.presentation.components.AzSecondaryButton
import ir.azanten.app.presentation.theme.*
import ir.azanten.app.util.DeviceCapabilities
import ir.azanten.app.util.QrCodeGenerator
import kotlinx.coroutines.delay

@Composable
fun AppUpdateHost(
    viewModel: AppUpdateViewModel
) {
    val state by viewModel.uiState.collectAsState()

    // While on Splash gate, AzSplashScreen owns the update UI; AppUpdateHost handles in-app manual checks.
    if (!state.startupProceeded) return

    val info = state.availableUpdate
    if (info == null || (state.dismissed && !state.isForced)) return

    Dialog(
        onDismissRequest = {
            if (!state.isForced) viewModel.dismissDialog()
        },
        properties = DialogProperties(
            dismissOnBackPress = !state.isForced,
            dismissOnClickOutside = !state.isForced,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            UpdateActionCard(
                info = info,
                state = state,
                viewModel = viewModel,
                dismissLabel = "فعلاً نه",
                onDismiss = { viewModel.dismissDialog() }
            )
        }
    }
}

@Composable
internal fun UpdateActionCard(
    info: AzAppVersionDto,
    state: AppUpdateUiState,
    viewModel: AppUpdateViewModel,
    dismissLabel: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isTv = remember(context) { DeviceCapabilities.isTv(context) }
    val primaryFocusRequester = remember { FocusRequester() }

    LaunchedEffect(info.latestVersionCode, state.needsInstallPermission) {
        delay(80)
        runCatching { primaryFocusRequester.requestFocus() }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is AppUpdateEvent.LaunchInstaller -> {
                    val launchIntent = Intent(event.intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { context.startActivity(launchIntent) }
                }
                is AppUpdateEvent.OpenPermissionSettings -> {
                    val opened = launchFirstAvailableIntent(context, event.intents)
                    if (!opened) {
                        viewModel.onPermissionSettingsLaunchFailed()
                    }
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onPermissionSettingsReturned()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val tvFallbackUrl = info.apkUrl?.takeIf { it.isNotBlank() } ?: info.storeUrl
    val showTvQr = BuildConfig.ALLOW_SELF_UPDATE && isTv && !tvFallbackUrl.isNullOrBlank()
    val qrBitmap = remember(tvFallbackUrl, showTvQr) {
        if (showTvQr) QrCodeGenerator.generateQrBitmap(tvFallbackUrl!!, size = 260) else null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = if (isTv) 640.dp else 460.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF22262E), PrimeSurface)
                )
            )
            .border(1.dp, BadgeOutline, RoundedCornerShape(24.dp))
            .padding(if (isTv) 26.dp else 22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Row + Version Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(PrimeBlue.copy(alpha = 0.2f))
                        .border(1.dp, PrimeBlue.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdate,
                        contentDescription = null,
                        tint = AzPrimaryLight,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (state.isForced) "به‌روزرسانی اجباری" else "نسخه جدید آماده است",
                        color = TextPrimary,
                        fontSize = if (isTv) 20.sp else 17.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = if (state.isForced) "برای ادامه استفاده لطفاً برنامه را به‌روزرسانی کنید"
                        else "نسخه جدید با بهبودهای عملکردی منتشر شده است",
                        color = TextTertiary,
                        fontSize = 12.sp
                    )
                }
            }

            // Version Transition Badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(PrimeBgDeep)
                    .border(1.dp, BadgeOutline, RoundedCornerShape(999.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    color = TextTertiary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = AzPrimaryLight,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "v${info.latestVersionName}",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(PrimeBlue)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        // Body Row (Details on Left, Compact QR on Right for TV)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!info.releaseNotes.isNullOrBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(PrimeBgDeep.copy(alpha = 0.65f))
                            .border(1.dp, BadgeOutline.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "تغییرات این نسخه",
                            color = TextTertiary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = info.releaseNotes,
                            color = TextSecondary,
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        )
                    }
                }

                if (state.needsInstallPermission) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(RatingGold.copy(alpha = 0.12f))
                            .border(1.dp, RatingGold.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = RatingGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (state.permissionSettingsUnavailable) {
                                "تنظیمات نصب در این تلویزیون در دسترس نیست؛ از کد QR یا دانلود مرورگر استفاده کنید."
                            } else {
                                "در صفحه بازشده، گزینه «نصب از این منبع» (Install unknown apps) را برای آذآنتن روشن کنید و برگردید."
                            },
                            color = RatingGold,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                    }
                }

                if (state.isDownloading) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(PrimeSurfaceHigh)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val pct = state.downloadProgress
                        if (pct != null) {
                            LinearProgressIndicator(
                                progress = { (pct / 100f).coerceIn(0f, 1f) },
                                color = PrimeBlue,
                                trackColor = PrimeBgDeep,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                            Text("در حال دانلود نسخه جدید: $pct%", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        } else {
                            LinearProgressIndicator(
                                color = PrimeBlue,
                                trackColor = PrimeBgDeep,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                            Text("در حال دانلود بسته به‌روزرسانی...", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                } else if (state.isInstalling && !state.installStatusMessage.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(InfoBlue.copy(alpha = 0.16f))
                            .border(1.dp, InfoBlue.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = AzPrimaryLight,
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = state.installStatusMessage,
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (!state.errorMessage.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ErrorRed.copy(alpha = 0.14f))
                            .border(1.dp, ErrorRed.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = state.errorMessage,
                            color = Color(0xFFFF8A93),
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            if (qrBitmap != null) {
                Column(
                    modifier = Modifier
                        .width(136.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(PrimeBgDeep.copy(alpha = 0.72f))
                        .border(1.dp, BadgeOutline.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        bitmap = qrBitmap,
                        contentDescription = "QR دانلود فایل نصبی",
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White)
                            .padding(5.dp)
                    )
                    Text(
                        text = "اسکن با گوشی برای دانلود فایل نصبی",
                        color = TextTertiary,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Action Buttons (Side-by-side on TV, stacked on mobile)
        val primaryLabel = when {
            state.needsInstallPermission -> "فعال‌سازی مجوز نصب (۱ کلیک)"
            BuildConfig.ALLOW_SELF_UPDATE && state.isDownloading -> "در حال دانلود..."
            BuildConfig.ALLOW_SELF_UPDATE && state.isInstalling -> "در حال نصب..."
            BuildConfig.ALLOW_SELF_UPDATE -> "دانلود و نصب نسخه جدید"
            BuildConfig.STORE_CHANNEL == "bazaar" -> "به‌روزرسانی از کافه‌بازار"
            BuildConfig.STORE_CHANNEL == "myket" -> "به‌روزرسانی از مایکت"
            BuildConfig.STORE_CHANNEL == "play" -> "به‌روزرسانی از گوگل‌پلی"
            else -> "دریافت نسخه جدید"
        }
        val primaryIcon = if (state.needsInstallPermission) Icons.Default.Security else Icons.Default.Download
        val showBrowserOption = BuildConfig.ALLOW_SELF_UPDATE &&
            (!info.apkUrl.isNullOrBlank() || !info.storeUrl.isNullOrBlank())

        val onPrimaryClick = {
            when {
                state.needsInstallPermission -> viewModel.openInstallPermissionShortcut()
                BuildConfig.ALLOW_SELF_UPDATE -> viewModel.startDirectDownload()
                else -> viewModel.openStoreOrBrowser(context, info)
            }
        }

        if (isTv) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AzPrimaryButton(
                    onClick = onPrimaryClick,
                    enabled = !state.isDownloading && !state.isInstalling,
                    modifier = Modifier
                        .weight(1.25f)
                        .height(50.dp)
                        .focusRequester(primaryFocusRequester)
                ) {
                    Icon(primaryIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(primaryLabel, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                if (showBrowserOption) {
                    AzSecondaryButton(
                        onClick = { viewModel.openStoreOrBrowser(context, info) },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("دانلود با مرورگر", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }

                if (!state.isForced) {
                    AzGhostButton(
                        onClick = onDismiss,
                        modifier = Modifier.height(50.dp)
                    ) {
                        Text(dismissLabel, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AzPrimaryButton(
                    onClick = onPrimaryClick,
                    enabled = !state.isDownloading && !state.isInstalling,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .focusRequester(primaryFocusRequester)
                ) {
                    Icon(primaryIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(primaryLabel, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                if (showBrowserOption) {
                    AzSecondaryButton(
                        onClick = { viewModel.openStoreOrBrowser(context, info) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("دانلود مستقیم با مرورگر", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }

                if (!state.isForced) {
                    AzGhostButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(dismissLabel, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

private fun launchFirstAvailableIntent(context: Context, intents: List<Intent>): Boolean {
    for (candidate in intents) {
        val intent = Intent(candidate).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val launched = runCatching {
            context.startActivity(intent)
        }.isSuccess
        if (launched) return true
    }
    return false
}
