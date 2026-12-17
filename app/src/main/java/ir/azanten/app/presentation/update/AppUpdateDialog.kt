package ir.azanten.app.presentation.update

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import ir.azanten.app.presentation.theme.*
import ir.azanten.app.util.DeviceCapabilities
import ir.azanten.app.util.QrCodeGenerator

@Composable
fun AppUpdateHost(
    viewModel: AppUpdateViewModel
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.checkOnStartup()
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

    val info = state.availableUpdate
    if (info == null || (state.dismissed && !state.isForced)) return

    Dialog(
        onDismissRequest = {
            if (!state.isForced) viewModel.dismissDialog()
        },
        properties = DialogProperties(
            dismissOnBackPress = !state.isForced,
            dismissOnClickOutside = !state.isForced
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(PrimeSurface)
                .border(1.dp, BadgeOutline, RoundedCornerShape(20.dp))
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(PrimeBlue.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = AzPrimaryLight)
                }
                Column {
                    Text(
                        text = if (state.isForced) "به‌روزرسانی اجباری" else "نسخه جدید آماده است",
                        color = TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "نسخه ${info.latestVersionName} (نسخه فعلی: ${BuildConfig.VERSION_NAME})",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            if (!info.releaseNotes.isNullOrBlank()) {
                Text(
                    text = info.releaseNotes,
                    color = TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )
            }

            if (state.needsInstallPermission) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(PrimeSurfaceHigh)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "برای نصب نسخه جدید، اجازه «نصب از این منبع» را در تنظیمات فعال کنید و برگردید.",
                        color = RatingGold,
                        fontSize = 12.sp
                    )
                }
            }

            if (state.isDownloading) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val pct = state.downloadProgress
                    if (pct != null) {
                        LinearProgressIndicator(
                            progress = { (pct / 100f).coerceIn(0f, 1f) },
                            color = PrimeBlue,
                            trackColor = PrimeSurfaceHigh,
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp))
                        )
                        Text("در حال دانلود: $pct%", color = TextSecondary, fontSize = 12.sp)
                    } else {
                        LinearProgressIndicator(
                            color = PrimeBlue,
                            trackColor = PrimeSurfaceHigh,
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp))
                        )
                        Text("در حال دانلود بسته به‌روزرسانی...", color = TextSecondary, fontSize = 12.sp)
                    }
                }
            }

            if (!state.errorMessage.isNullOrBlank()) {
                Text(state.errorMessage!!, color = ErrorRed, fontSize = 12.sp)
            }

            val tvFallbackUrl = info.apkUrl?.takeIf { it.isNotBlank() } ?: info.storeUrl
            if (BuildConfig.ALLOW_SELF_UPDATE && DeviceCapabilities.isTv(context) && !tvFallbackUrl.isNullOrBlank()) {
                val qrBitmap = remember(tvFallbackUrl) { QrCodeGenerator.generateQrBitmap(tvFallbackUrl, size = 260) }
                if (qrBitmap != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(PrimeSurfaceHigh)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            bitmap = qrBitmap,
                            contentDescription = "QR دانلود فایل نصبی",
                            modifier = Modifier
                                .size(78.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White)
                                .padding(4.dp)
                        )
                        Text(
                            text = "در صورت محدودیت نصب روی تلویزیون، این کد را اسکن کرده و فایل APK را دریافت کنید.",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val primaryLabel = when {
                    state.needsInstallPermission -> "باز کردن تنظیمات مجوز نصب"
                    BuildConfig.ALLOW_SELF_UPDATE && state.isDownloading -> "در حال دانلود..."
                    BuildConfig.ALLOW_SELF_UPDATE -> "دانلود و نصب خودکار"
                    BuildConfig.STORE_CHANNEL == "bazaar" -> "به‌روزرسانی از کافه‌بازار"
                    BuildConfig.STORE_CHANNEL == "myket" -> "به‌روزرسانی از مایکت"
                    BuildConfig.STORE_CHANNEL == "play" -> "به‌روزرسانی از گوگل‌پلی"
                    else -> "دریافت نسخه جدید"
                }

                Button(
                    onClick = {
                        when {
                            state.needsInstallPermission -> {
                                runCatching { context.startActivity(viewModel.buildUnknownSourcesIntent()) }
                            }
                            BuildConfig.ALLOW_SELF_UPDATE -> viewModel.startDirectDownload()
                            else -> viewModel.openStoreOrBrowser(context, info)
                        }
                    },
                    enabled = !state.isDownloading,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimeBlue),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(primaryLabel, color = Color.White, fontWeight = FontWeight.Bold)
                }

                if (BuildConfig.ALLOW_SELF_UPDATE && (!info.apkUrl.isNullOrBlank() || !info.storeUrl.isNullOrBlank())) {
                    OutlinedButton(
                        onClick = { viewModel.openStoreOrBrowser(context, info) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("دانلود مستقیم با مرورگر", color = TextPrimary, fontSize = 13.sp)
                    }
                }

                if (!state.isForced) {
                    TextButton(
                        onClick = { viewModel.dismissDialog() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("فعلاً نه", color = TextSecondary)
                    }
                }
            }
        }
    }
}
