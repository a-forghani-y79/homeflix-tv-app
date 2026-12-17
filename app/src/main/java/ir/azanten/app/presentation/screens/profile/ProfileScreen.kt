package ir.azanten.app.presentation.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModelStoreOwner
import ir.azanten.app.BuildConfig
import ir.azanten.app.presentation.components.AzAppScaffold
import ir.azanten.app.presentation.components.AzLoadingState
import ir.azanten.app.presentation.navigation.Screen
import ir.azanten.app.presentation.theme.*
import ir.azanten.app.presentation.update.AppUpdateViewModel
import ir.azanten.app.util.AzFormatters

@Composable
fun ProfileScreen(
    onNavigate: (String) -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val activityOwner = LocalContext.current as? ViewModelStoreOwner
    val updateViewModel: AppUpdateViewModel = if (activityOwner != null) {
        hiltViewModel(viewModelStoreOwner = activityOwner)
    } else {
        hiltViewModel()
    }
    val updateState by updateViewModel.uiState.collectAsState()

    // OTP Switch Profile Dialog
    if (state.otpTargetProfile != null) {
        var otp by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { viewModel.dismissOtpDialog() },
            containerColor = PrimeSurface,
            title = { Text("تغییر پروفایل به ${state.otpTargetProfile!!.name}", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("کد تایید ۶ رقمی ارسال‌شده به شماره موبایل خود را وارد کنید:", color = TextSecondary, fontSize = 12.sp)
                    OutlinedTextField(
                        value = otp,
                        onValueChange = { if (it.length <= 6) otp = it },
                        placeholder = { Text("000000", color = TextTertiary) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimeBlue,
                            unfocusedBorderColor = BadgeOutline,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmSwitchProfile(otp) },
                    enabled = otp.length == 6 && !state.actionBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimeBlue)
                ) {
                    Text("تایید و تغییر", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissOtpDialog() }) {
                    Text("انصراف", color = TextSecondary)
                }
            }
        )
    }

    // Create Profile Dialog
    if (state.showCreateDialog) {
        var name by remember { mutableStateOf("") }
        val options = remember(state.ageClasses) {
            if (state.ageClasses.isNotEmpty()) {
                state.ageClasses.map { it.title to it.key.replace("PLUS_", "+") }
            } else {
                listOf("+۶" to "+6", "+۱۲" to "+12", "+۱۵" to "+15", "+۱۸" to "+18")
            }
        }
        var selectedAge by remember { mutableStateOf(options.lastOrNull()?.second ?: "+18") }

        AlertDialog(
            onDismissRequest = { viewModel.dismissCreateDialog() },
            containerColor = PrimeSurface,
            title = { Text("ایجاد پروفایل جدید", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= 50) name = it },
                        label = { Text("نام پروفایل", color = TextSecondary) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimeBlue,
                            unfocusedBorderColor = BadgeOutline,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("محدودیت سنی:", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        options.forEach { (label, value) ->
                            FilterChip(
                                selected = selectedAge == value,
                                onClick = { selectedAge = value },
                                label = { Text(label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimeBlue,
                                    selectedLabelColor = Color.White,
                                    containerColor = PrimeSurfaceHigh,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.createProfile(name, selectedAge) },
                    enabled = name.isNotBlank() && !state.actionBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimeBlue)
                ) {
                    Text("ایجاد پروفایل", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissCreateDialog() }) {
                    Text("انصراف", color = TextSecondary)
                }
            }
        )
    }

    AzAppScaffold(
        currentRoute = Screen.Profile.route,
        onNavigate = onNavigate
    ) { innerPadding ->
        if (state.isLoading) {
            AzLoadingState(Modifier.padding(innerPadding))
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Account Header
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(PrimeSurface)
                            .border(1.dp, BadgeOutline, RoundedCornerShape(16.dp))
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(PrimeBlue.copy(alpha = 0.2f))
                                    .border(1.5.dp, PrimeBlue, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = AzPrimaryLight, modifier = Modifier.size(28.dp))
                            }
                            Column {
                                Text(
                                    text = state.claims.name ?: "کاربر آذآنتن",
                                    color = TextPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (!state.claims.preferredUsername.isNullOrBlank()) {
                                    Text(state.claims.preferredUsername!!, color = TextSecondary, fontSize = 12.sp)
                                }
                            }
                        }

                        Button(
                            onClick = { viewModel.logout(onLoggedOut) },
                            colors = ButtonDefaults.buttonColors(containerColor = ErrorRed.copy(alpha = 0.2f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("خروج", color = ErrorRed, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }

                if (!state.statusMessage.isNullOrBlank()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(PrimeSurfaceHigh)
                                .border(1.dp, PrimeBlue.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Text(state.statusMessage!!, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                // Quick Navigation Shortcuts (matching Header account menu)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProfileMenuRow(Icons.Default.WorkspacePremium, "اشتراک و پرداخت‌ها") { onNavigate(Screen.Subscriptions.route) }
                        ProfileMenuRow(Icons.Default.CardGiftcard, "باشگاه مشتریان و جوایز") { onNavigate(Screen.Club.route) }
                        ProfileMenuRow(Icons.Default.Bookmark, "لیست تماشا و ذخیره‌شده‌ها") { onNavigate(Screen.MyList.route) }
                        ProfileMenuRow(Icons.Default.Notifications, "اعلانات") { onNavigate(Screen.Notifications.route) }
                        ProfileMenuRow(
                            icon = Icons.Default.SystemUpdate,
                            title = if (updateState.isChecking) {
                                "در حال بررسی نسخه جدید..."
                            } else {
                                "بررسی به‌روزرسانی (نسخه ${BuildConfig.VERSION_NAME} · ${BuildConfig.STORE_CHANNEL})"
                            }
                        ) {
                            updateViewModel.checkForUpdate(manual = true)
                        }
                        val updateFeedback = updateState.upToDateMessage ?: updateState.errorMessage
                        if (!updateFeedback.isNullOrBlank()) {
                            Text(
                                text = updateFeedback,
                                color = if (updateState.errorMessage != null) ErrorRed else SuccessGreen,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                        }
                    }
                }

                // Watch Profiles Section
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("پروفایل‌های تماشا", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        TextButton(onClick = { viewModel.openCreateDialog() }) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = AzPrimaryLight, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("افزودن پروفایل", color = AzPrimaryLight, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }

                itemsIndexed(state.profiles, key = { idx, profile -> "prof_${profile.id}_$idx" }) { _, profile ->
                    val isCurrent = profile.id == state.claims.selectedProfileId
                    var isFocused by remember { mutableStateOf(false) }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isCurrent) PrimeBlue.copy(alpha = 0.14f) else PrimeSurface)
                            .border(
                                width = if (isCurrent || isFocused) 2.dp else 1.dp,
                                color = if (isCurrent) PrimeBlue else if (isFocused) Color.White else BadgeOutline,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .onFocusChanged { isFocused = it.isFocused }
                            .focusable()
                            .clickable(enabled = !isCurrent && !state.actionBusy) {
                                viewModel.requestSwitchProfile(profile)
                            }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(profile.name, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            val ageLabel = AzFormatters.formatAgeClass(profile.ageClass).ifBlank { "همه سنین" }
                            Text("محدودیت سنی: $ageLabel", color = TextSecondary, fontSize = 12.sp)
                        }
                        if (isCurrent) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = PrimeBlue, modifier = Modifier.size(18.dp))
                                Text("فعال", color = AzPrimaryLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Text("انتخاب", color = AzPrimaryLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isFocused) PrimeSurfaceHigh else PrimeSurface)
            .border(
                width = if (isFocused) 1.5.dp else 1.dp,
                color = if (isFocused) PrimeBlue else BadgeOutline,
                shape = RoundedCornerShape(12.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, contentDescription = null, tint = AzPrimaryLight, modifier = Modifier.size(20.dp))
            Text(title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
        Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = TextTertiary)
    }
}
