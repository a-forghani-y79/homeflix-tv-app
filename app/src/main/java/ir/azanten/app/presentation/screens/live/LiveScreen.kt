package ir.azanten.app.presentation.screens.live

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import ir.azanten.app.presentation.components.*
import ir.azanten.app.presentation.navigation.Screen
import ir.azanten.app.presentation.theme.*

@Composable
fun LiveScreen(
    onNavigate: (String) -> Unit,
    onOpenLive: (String) -> Unit,
    viewModel: LiveViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    AzAppScaffold(
        currentRoute = Screen.Live.route,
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
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(PrimeBlue)
                )
                Column {
                    Text(
                        text = "پخش زنده و رویدادها",
                        color = TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "کانال‌ها و رویدادهای ورزشی و سرگرمی در حال پخش",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (val state = uiState) {
                is LiveUiState.Loading -> AzLoadingState(Modifier.weight(1f))
                is LiveUiState.Error -> AzErrorState(
                    message = state.message,
                    onRetry = { viewModel.loadLives() },
                    modifier = Modifier.weight(1f)
                )
                is LiveUiState.Success -> {
                    if (state.lives.isEmpty()) {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "در حال حاضر پخش زنده‌ای فعال نیست",
                                color = TextSecondary,
                                fontSize = 15.sp
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 250.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            itemsIndexed(state.lives, key = { idx, live -> "${live.id}_${live.slug}_$idx" }) { _, live ->
                                AzHorizontalCard(
                                    item = live,
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onOpenLive(live.slug) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
