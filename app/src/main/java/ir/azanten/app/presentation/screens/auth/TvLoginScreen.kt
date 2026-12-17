package ir.azanten.app.presentation.screens.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import ir.azanten.app.presentation.theme.*

@Composable
fun TvLoginScreen(
    onAuthenticated: () -> Unit,
    onNavigateBack: () -> Unit,
    viewModel: TvLoginViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        if (uiState is TvLoginState.Initial) {
            viewModel.startTvLogin()
        }
    }

    LaunchedEffect(uiState) {
        if (uiState is TvLoginState.Authenticated) {
            onAuthenticated()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PrimeBg),
        contentAlignment = Alignment.Center
    ) {
        when (val state = uiState) {
            is TvLoginState.Initial, is TvLoginState.Loading -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator(color = NetflixRed)
                    Text(
                        text = "در حال اتصال به سرور و ایجاد کد ورود...",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            is TvLoginState.CodeReceived -> {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 48.dp, vertical = 32.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Column: QR Code Box
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 24.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(240.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.White)
                                .padding(14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (state.qrBitmap != null) {
                                Image(
                                    bitmap = state.qrBitmap,
                                    contentDescription = "QR Code Login",
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.QrCodeScanner,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(96.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "۱. اسکن کد QR با دوربین گوشی",
                            color = TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "دوربین گوشی خود را روبروی این کد بگیرید",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    }

                    // Divider
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight(0.7f)
                            .background(Color.White.copy(alpha = 0.15f))
                    )

                    // Right Column: Short Memorable Link & Code
                    Column(
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1.3f)
                            .padding(start = 36.dp)
                    ) {
                        Text(
                            text = "ورود سریع به تلویزیون",
                            color = NetflixRed,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "یا در مرورگر موبایل، آدرس زیر را باز کنید:",
                            color = TextSecondary,
                            fontSize = 15.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Memorable URL Badge
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(PrimeSurface)
                                .border(1.dp, NetflixRed.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            val displayUrl = state.url.removePrefix("https://").removePrefix("http://")
                            Text(
                                text = displayUrl,
                                color = TextPrimary,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = "کد ورود شما:",
                            color = TextSecondary,
                            fontSize = 14.sp
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Code display
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF1E1E1E))
                                .border(1.5.dp, Color(0xFF444444), RoundedCornerShape(12.dp))
                                .padding(horizontal = 24.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = state.code.chunked(1).joinToString("  "),
                                color = RatingGold,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 4.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Timer & Live status
                        val minutes = state.remainingSeconds / 60
                        val seconds = state.remainingSeconds % 60
                        val timerText = String.format("%02d:%02d", minutes, seconds)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(SuccessGreen)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "منتظر تایید در گوشی... (اعتبار: $timerText)",
                                color = TextTertiary,
                                fontSize = 13.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // Action Buttons
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            TvButton(
                                text = "کد جدید",
                                icon = Icons.Rounded.Refresh,
                                onClick = { viewModel.startTvLogin() }
                            )

                            TvButton(
                                text = "تغییر روش ورود",
                                icon = Icons.Rounded.ArrowBack,
                                onClick = onNavigateBack
                            )
                        }
                    }
                }
            }

            is TvLoginState.Error -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(32.dp)
                ) {
                    Text(
                        text = "خطا در ورود به تلویزیون",
                        color = ErrorRed,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = state.message,
                        color = TextSecondary,
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        TvButton(
                            text = "تلاش مجدد",
                            icon = Icons.Rounded.Refresh,
                            onClick = { viewModel.startTvLogin() }
                        )
                        TvButton(
                            text = "بازگشت",
                            icon = Icons.Rounded.ArrowBack,
                            onClick = onNavigateBack
                        )
                    }
                }
            }

            is TvLoginState.Authenticated -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator(color = SuccessGreen)
                    Text(
                        text = "ورود با موفقیت انجام شد! در حال انتقال به برنامه...",
                        color = SuccessGreen,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun TvButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }

    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isFocused) NetflixRed else PrimeSurface,
            contentColor = Color.White
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .onFocusChanged { isFocused = it.isFocused }
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) Color.White else Color(0xFF333333),
                shape = RoundedCornerShape(12.dp)
            )
            .height(46.dp)
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(text = text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}
