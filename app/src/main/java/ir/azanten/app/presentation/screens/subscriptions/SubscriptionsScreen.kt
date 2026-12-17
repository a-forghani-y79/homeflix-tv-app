package ir.azanten.app.presentation.screens.subscriptions

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import ir.azanten.app.presentation.components.AzAppScaffold
import ir.azanten.app.presentation.components.AzErrorState
import ir.azanten.app.presentation.components.AzLoadingState
import ir.azanten.app.presentation.navigation.Screen
import ir.azanten.app.presentation.theme.*
import ir.azanten.app.util.AzFormatters
import ir.azanten.app.util.DeviceCapabilities

@Composable
fun SubscriptionsScreen(
    requiredNotice: Boolean = false,
    onNavigate: (String) -> Unit,
    viewModel: SubscriptionsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val isTv = remember(context) { DeviceCapabilities.isTv(context) }

    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateFlow.collectAsState()
    var resumedOnce by remember { mutableStateOf(false) }

    LaunchedEffect(lifecycleState) {
        if (lifecycleState == Lifecycle.State.RESUMED) {
            if (resumedOnce) {
                viewModel.load()
            }
            resumedOnce = true
        }
    }

    // TV QR payment modal
    if (state.pendingPaymentLink != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearPendingPayment() },
            containerColor = PrimeSurface,
            title = { Text("پرداخت با گوشی", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "برای پرداخت امن اشتراک، کد QR زیر را با گوشی خود اسکن کنید و پس از تکمیل پرداخت، وضعیت را بررسی کنید.",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                    if (state.pendingPaymentQr != null) {
                        Box(
                            modifier = Modifier
                                .size(190.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White)
                                .padding(10.dp)
                        ) {
                            Image(bitmap = state.pendingPaymentQr!!, contentDescription = null, modifier = Modifier.fillMaxSize())
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearPendingPayment()
                        viewModel.load()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimeBlue)
                ) {
                    Text("پرداخت انجام شد / بررسی وضعیت", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.clearPendingPayment() }) {
                    Text("بستن", color = TextSecondary)
                }
            }
        )
    }

    AzAppScaffold(
        currentRoute = Screen.Subscriptions.route,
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
                Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = PrimeBlue, modifier = Modifier.size(26.dp))
                Text("اشتراک و پرداخت‌ها", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Black)
            }

            Spacer(Modifier.height(14.dp))

            when {
                state.isLoading -> AzLoadingState(Modifier.weight(1f))
                state.error != null -> AzErrorState(state.error!!, onRetry = { viewModel.load() }, Modifier.weight(1f))
                state.data != null -> {
                    val data = state.data!!
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (requiredNotice && !data.subscribed) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(RatingGold.copy(alpha = 0.14f))
                                        .border(1.dp, RatingGold.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = RatingGold)
                                    Column {
                                        Text("برای تماشای این محتوا به اشتراک نیاز دارید", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text("یکی از طرح‌های زیر را انتخاب و فعال کنید.", color = TextSecondary, fontSize = 12.sp)
                                    }
                                }
                            }
                        }

                        if (!state.statusMessage.isNullOrBlank()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(SuccessGreen.copy(alpha = 0.18f))
                                        .border(1.dp, SuccessGreen, RoundedCornerShape(12.dp))
                                        .padding(12.dp)
                                ) {
                                    Text(state.statusMessage!!, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }

                        // Current Subscription Status Card
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(PrimeSurface)
                                    .border(
                                        1.dp,
                                        if (data.subscribed) PrimeBlue.copy(alpha = 0.5f) else BadgeOutline,
                                        RoundedCornerShape(16.dp)
                                    )
                                    .padding(16.dp)
                            ) {
                                if (data.subscribed) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = "اشتراک فعال - ${AzFormatters.tierLabel(data.tier)}",
                                                color = TextPrimary,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "شروع: ${AzFormatters.formatEpochDate(data.startDate)} • انقضا: ${AzFormatters.formatEpochDate(data.endDate)}",
                                                color = TextSecondary,
                                                fontSize = 12.sp
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(PrimeBlue)
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "${AzFormatters.toFaDigits(state.daysLeft)} روز باقی‌مانده",
                                                color = Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("هنوز اشتراکی ندارید", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                        Text("برای دسترسی کامل به محتوا، یکی از طرح‌های زیر را تهیه کنید.", color = TextSecondary, fontSize = 12.sp)
                                    }
                                }
                            }
                        }

                        // Available Tiers
                        if (data.tiers.isNotEmpty()) {
                            item {
                                Text("طرح‌های اشتراک", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                            itemsIndexed(data.tiers.orEmpty(), key = { idx, tier -> "tier_${tier.tier}_${tier.durationMonths}_$idx" }) { _, tier ->
                                val selected = state.selectedTierCode == tier.tier
                                var isFocused by remember { mutableStateOf(false) }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (selected) PrimeSurfaceHigh else PrimeSurface)
                                        .border(
                                            width = if (selected || isFocused) 2.dp else 1.dp,
                                            color = if (selected) PrimeBlue else if (isFocused) Color.White else BadgeOutline,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .onFocusChanged { isFocused = it.isFocused }
                                        .focusable()
                                        .clickable { viewModel.selectTier(tier.tier) }
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(AzFormatters.tierLabel(tier.tier), color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${AzFormatters.formatPrice(tier.effectivePrice)} تومان",
                                            color = RatingGold,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }

                                    val discountText = if ((tier.offPercent ?: 0) > 0) " • ${AzFormatters.toFaDigits(tier.offPercent)}٪ تخفیف" else ""
                                    Text(
                                        text = "به مدت ${AzFormatters.toFaDigits(tier.durationMonths)} ماه$discountText",
                                        color = TextSecondary,
                                        fontSize = 12.sp
                                    )

                                    if (selected) {
                                        OutlinedTextField(
                                            value = state.couponCode,
                                            onValueChange = { viewModel.updateCoupon(it) },
                                            placeholder = { Text("کد تخفیف (اختیاری)", color = TextTertiary, fontSize = 12.sp) },
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = PrimeBlue,
                                                unfocusedBorderColor = BadgeOutline,
                                                focusedTextColor = TextPrimary,
                                                unfocusedTextColor = TextPrimary
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        )

                                        Button(
                                            onClick = {
                                                viewModel.buySelectedTier(
                                                    onOpenExternalUrl = { url ->
                                                        runCatching {
                                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                                        }
                                                    },
                                                    isTv = isTv
                                                )
                                            },
                                            enabled = !state.isBuying,
                                            colors = ButtonDefaults.buttonColors(containerColor = PrimeBlue),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth().height(44.dp)
                                        ) {
                                            if (state.isBuying) {
                                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                            } else {
                                                Text(
                                                    text = "پرداخت برای ${AzFormatters.tierLabel(tier.tier)}",
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Invoices History
                        if (data.invoices.isNotEmpty()) {
                            item {
                                Text("تاریخچه پرداخت‌ها", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                            itemsIndexed(data.invoices.orEmpty(), key = { idx, inv -> "inv_${inv.id}_$idx" }) { _, inv ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(PrimeSurface)
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(inv.itemName ?: "اشتراک", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(inv.invoiceNo, color = TextTertiary, fontSize = 11.sp)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("${AzFormatters.formatPrice(inv.amount)} تومان", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(
                                            text = AzFormatters.invoiceStatusLabel(inv.status),
                                            color = if (inv.status == "VERIFIED") SuccessGreen else TextSecondary,
                                            fontSize = 11.sp
                                        )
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
