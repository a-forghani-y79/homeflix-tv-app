package ir.azanten.app.presentation.screens.club

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import ir.azanten.app.presentation.components.AzAppScaffold
import ir.azanten.app.presentation.components.AzErrorState
import ir.azanten.app.presentation.components.AzLoadingState
import ir.azanten.app.presentation.navigation.Screen
import ir.azanten.app.presentation.theme.*
import ir.azanten.app.util.AzFormatters
import ir.azanten.app.util.DeviceCapabilities

@Composable
fun ClubScreen(
    onNavigate: (String) -> Unit,
    viewModel: ClubViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val isPhone = remember(context) { DeviceCapabilities.isPhone(context) }

    AzAppScaffold(
        currentRoute = Screen.Club.route,
        onNavigate = onNavigate
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = RatingGold, modifier = Modifier.size(28.dp))
                Column {
                    Text("باشگاه مشتریان و ماموریت‌ها", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Text("با دعوت دوستان خود به آذآنتن، اشتراک رایگان هدیه بگیرید", color = TextSecondary, fontSize = 12.sp)
                }
            }

            Spacer(Modifier.height(14.dp))

            when (val state = uiState) {
                is ClubUiState.Loading -> AzLoadingState(Modifier.weight(1f))
                is ClubUiState.Error -> AzErrorState(state.message, onRetry = { viewModel.loadClub() }, Modifier.weight(1f))
                is ClubUiState.Success -> {
                    val data = state.data
                    var copied by remember { mutableStateOf(false) }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (!state.statusMessage.isNullOrBlank()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(SuccessGreen.copy(alpha = 0.2f))
                                        .border(1.dp, SuccessGreen, RoundedCornerShape(12.dp))
                                        .padding(12.dp)
                                ) {
                                    Text(state.statusMessage, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }

                        // Referral Code + QR + Share Box
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(PrimeSurface)
                                    .border(1.dp, PrimeBlue.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("کد معرف اختصاصی شما:", color = TextSecondary, fontSize = 12.sp)
                                    Text(
                                        text = data.referralCode.ifBlank { "..." },
                                        color = RatingGold,
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    if (data.shareUrl.isNotBlank()) {
                                        Text(data.shareUrl, color = TextTertiary, fontSize = 11.sp)
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (data.shareUrl.isNotBlank()) {
                                            Button(
                                                onClick = {
                                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                    clipboard.setPrimaryClip(ClipData.newPlainText("AzAnten Referral", data.shareUrl))
                                                    copied = true
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = PrimeBlue),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(if (copied) "کپی شد!" else "کپی لینک", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }

                                            if (isPhone) {
                                                OutlinedButton(
                                                    onClick = {
                                                        val send = Intent(Intent.ACTION_SEND).apply {
                                                            type = "text/plain"
                                                            putExtra(Intent.EXTRA_TEXT, "با لینک من در آذآنتن ثبت‌نام کن و ۱۰٪ تخفیف بگیر:\n${data.shareUrl}")
                                                        }
                                                        context.startActivity(Intent.createChooser(send, "دعوت از دوستان"))
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                                ) {
                                                    Icon(Icons.Default.Share, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("اشتراک", color = TextPrimary, fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    }
                                }

                                if (state.qrBitmap != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(104.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.White)
                                            .padding(6.dp)
                                    ) {
                                        Image(
                                            bitmap = state.qrBitmap,
                                            contentDescription = "QR دعوت از دوستان",
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }
                        }

                        // KPI Cards
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ClubStatCard("دعوت کل", "${AzFormatters.toFaDigits(data.totalInvites)} نفر", TextPrimary, Modifier.weight(1f))
                                ClubStatCard("دعوت فعال", "${AzFormatters.toFaDigits(data.qualifiedInvites)} نفر", SuccessGreen, Modifier.weight(1f))
                                ClubStatCard("بازدید لینک", "${AzFormatters.toFaDigits(data.totalClicks)} بار", InfoBlue, Modifier.weight(1f))
                            }
                        }

                        item {
                            Text("ماموریت‌های پاداش اشتراک", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }

                        itemsIndexed(data.missions.orEmpty(), key = { idx, mission -> "mission_${mission.id}_$idx" }) { _, mission ->
                            var isFocused by remember { mutableStateOf(false) }
                            val currentCount = mission.currentCount.coerceAtLeast(data.qualifiedInvites.toInt())
                            val progress = (currentCount.toFloat() / mission.requiredInvites.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val canClaim = !mission.isRewardClaimed &&
                                (mission.isCompleted || currentCount >= mission.requiredInvites)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(PrimeSurface)
                                    .border(
                                        width = if (isFocused) 2.dp else 1.dp,
                                        color = if (isFocused) PrimeBlue else BadgeOutline,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(mission.title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    if (!mission.description.isNullOrBlank()) {
                                        Spacer(Modifier.height(3.dp))
                                        Text(mission.description, color = TextSecondary, fontSize = 12.sp)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        color = if (mission.isCompleted) SuccessGreen else PrimeBlue,
                                        trackColor = PrimeSurfaceHigh,
                                        modifier = Modifier
                                            .fillMaxWidth(0.85f)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                    )
                                    Spacer(Modifier.height(5.dp))
                                    Text(
                                        text = "${AzFormatters.toFaDigits(minOf(currentCount, mission.requiredInvites))} از ${AzFormatters.toFaDigits(mission.requiredInvites)} نفر • ${AzFormatters.toFaDigits(mission.rewardDurationDays)} روز رایگان",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }

                                Spacer(Modifier.width(12.dp))

                                when {
                                    mission.isRewardClaimed -> {
                                        Text("دریافت شده ✓", color = SuccessGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                    canClaim -> {
                                        Button(
                                            onClick = { viewModel.claimMission(mission.id) },
                                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                            modifier = Modifier
                                                .onFocusChanged { isFocused = it.isFocused }
                                                .focusable()
                                        ) {
                                            Text("دریافت پاداش", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                    }
                                    else -> {
                                        Text("در حال انجام", color = TextTertiary, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClubStatCard(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(PrimeSurface)
            .border(1.dp, BadgeOutline, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Text(text = label, color = TextSecondary, fontSize = 11.sp)
        Spacer(Modifier.height(4.dp))
        Text(text = value, color = valueColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}
