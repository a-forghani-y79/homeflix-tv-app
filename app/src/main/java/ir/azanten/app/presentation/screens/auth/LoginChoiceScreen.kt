package ir.azanten.app.presentation.screens.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.azanten.app.R
import ir.azanten.app.presentation.theme.*
import ir.azanten.app.util.DeviceCapabilities

@Composable
fun LoginChoiceScreen(
    onSelectTvLogin: () -> Unit,
    onSelectRegularLogin: () -> Unit
) {
    val context = LocalContext.current
    val isTv = remember(context) { DeviceCapabilities.isTv(context) }
    val isPhone = remember(context) { DeviceCapabilities.isPhone(context) }
    val defaultFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        if (isTv) {
            try {
                defaultFocusRequester.requestFocus()
            } catch (_: Exception) {}
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(PrimeBg, Color(0xFF140507), PrimeBg)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (isPhone) 20.dp else 32.dp, vertical = 24.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.az_anten_logo),
                contentDescription = "آذآنتن",
                modifier = Modifier.size(if (isPhone) 68.dp else 82.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "آذآنتن",
                color = NetflixRed,
                fontSize = if (isPhone) 32.sp else 40.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "روش ورود خود را انتخاب نمایید",
                color = TextPrimary,
                fontSize = if (isPhone) 18.sp else 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (isPhone)
                    "برای ورود سریع روی موبایل از حساب کاربری یکپارچه استفاده کنید"
                else
                    "کاربران تلویزیون هوشمند می‌توانند با اسکن سریع QR یا لینک کوتاه وارد شوند",
                color = TextSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(28.dp))

            if (isPhone) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LoginOptionCard(
                        title = "ورود با حساب کاربری",
                        subtitle = "ورود مستقیم یکپارچه (SSO) با شماره موبایل و کد پیامک",
                        badgeText = "پیشنهادی برای موبایل",
                        badgeColor = NetflixRed,
                        icon = Icons.Rounded.PhoneAndroid,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onSelectRegularLogin
                    )

                    LoginOptionCard(
                        title = "ورود سریع تلویزیون",
                        subtitle = "اسکن کد QR با گوشی یا باز کردن آدرس کوتاه در مرورگر",
                        badgeText = "تلویزیون هوشمند",
                        badgeColor = AzSecondary,
                        icon = Icons.Rounded.Tv,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onSelectTvLogin
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .wrapContentHeight(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LoginOptionCard(
                        title = "ورود سریع تلویزیون",
                        subtitle = "اسکن کد QR با گوشی یا باز کردن آدرس کوتاه در مرورگر",
                        badgeText = "پیشنهادی برای تلویزیون",
                        badgeColor = NetflixRed,
                        icon = Icons.Rounded.Tv,
                        focusRequester = defaultFocusRequester,
                        modifier = Modifier.weight(1f),
                        onClick = onSelectTvLogin
                    )

                    LoginOptionCard(
                        title = "ورود با حساب کاربری",
                        subtitle = "ورود مستقیم یکپارچه (SSO) با شماره موبایل و کد پیامک",
                        badgeText = "موبایل و تبلت",
                        badgeColor = AzSecondary,
                        icon = Icons.Rounded.PhoneAndroid,
                        modifier = Modifier.weight(1f),
                        onClick = onSelectRegularLogin
                    )
                }
            }
        }
    }
}

@Composable
private fun LoginOptionCard(
    title: String,
    subtitle: String,
    badgeText: String,
    badgeColor: Color,
    icon: ImageVector,
    focusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { isFocused = it.isFocused }
            .scale(if (isFocused) 1.03f else 1.0f)
            .clip(RoundedCornerShape(20.dp))
            .background(if (isFocused) PrimeSurfaceHigh else PrimeSurface)
            .border(
                width = if (isFocused) 3.dp else 1.dp,
                color = if (isFocused) NetflixRed else BadgeOutline,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .focusable()
            .padding(20.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(badgeColor.copy(alpha = 0.25f))
                    .border(1.dp, badgeColor, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = badgeText,
                    color = if (badgeColor == NetflixRed) AzPrimaryLight else TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(if (isFocused) NetflixRed else PrimeSurfaceHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = title,
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )
        }
    }
}
