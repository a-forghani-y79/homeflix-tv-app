package ir.azanten.app.presentation.update

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.azanten.app.BuildConfig
import ir.azanten.app.R
import ir.azanten.app.presentation.theme.*

@Composable
fun AzSplashScreen(
    viewModel: AppUpdateViewModel
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.runStartupCheck()
    }

    val updateInfo = state.availableUpdate
    val showingUpdateCard = state.startupCheckCompleted && updateInfo != null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(PrimeBgDeep, Color(0xFF1E080C), PrimeBg)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (showingUpdateCard) 12.dp else 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.az_anten_logo),
                    contentDescription = "آذآنتن",
                    modifier = Modifier.size(if (showingUpdateCard) 54.dp else 88.dp)
                )

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "آذآنتن",
                        color = TextPrimary,
                        fontSize = if (showingUpdateCard) 24.sp else 30.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "نسخه ${BuildConfig.VERSION_NAME} (${BuildConfig.STORE_CHANNEL})",
                        color = TextTertiary,
                        fontSize = 12.sp
                    )
                }
            }

            if (showingUpdateCard) {
                Spacer(modifier = Modifier.height(4.dp))
                UpdateActionCard(
                    info = updateInfo!!,
                    state = state,
                    viewModel = viewModel,
                    dismissLabel = "ادامه به برنامه",
                    onDismiss = { viewModel.proceedFromSplash() }
                )
            } else {
                Spacer(modifier = Modifier.height(12.dp))
                LinearProgressIndicator(
                    color = PrimeBlue,
                    trackColor = PrimeSurfaceHigh,
                    modifier = Modifier
                        .width(200.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
                Text(
                    text = "در حال بررسی سازگاری نسخه...",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
        }
    }
}
