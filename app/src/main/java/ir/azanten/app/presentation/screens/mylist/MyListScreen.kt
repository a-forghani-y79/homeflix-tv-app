package ir.azanten.app.presentation.screens.mylist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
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
import androidx.hilt.navigation.compose.hiltViewModel
import ir.azanten.app.data.remote.dto.AzMediaKind
import ir.azanten.app.presentation.components.*
import ir.azanten.app.presentation.navigation.Screen
import ir.azanten.app.presentation.theme.*
import ir.azanten.app.util.AzFormatters
import ir.azanten.app.util.DeviceCapabilities

@Composable
fun MyListScreen(
    onNavigate: (String) -> Unit,
    onOpenMovie: (String) -> Unit,
    onOpenSeries: (String) -> Unit,
    onOpenLive: (String) -> Unit,
    viewModel: MyListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val isTv = remember(context) { DeviceCapabilities.isTv(context) }

    AzAppScaffold(
        currentRoute = Screen.MyList.route,
        onNavigate = onNavigate
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Bookmark, contentDescription = null, tint = AzPrimaryLight)
                    Text("لیست تماشا و ذخیره‌شده‌ها", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Black)
                }
                val count = (uiState as? MyListUiState.Success)?.items?.size ?: 0
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(PrimeSurface)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "${AzFormatters.toFaDigits(count)} عنوان",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            when (val state = uiState) {
                is MyListUiState.Loading -> AzLoadingState(Modifier.weight(1f))
                is MyListUiState.Error -> AzErrorState(state.message, onRetry = { viewModel.loadMyList() }, Modifier.weight(1f))
                is MyListUiState.Success -> {
                    if (state.items.isEmpty()) {
                        Column(
                            modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("لیست تماشای شما خالی است", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "فیلم‌ها و سریال‌های مورد علاقه خود را برای دسترسی سریع‌تر ذخیره کنید.",
                                color = TextSecondary,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = { onNavigate(Screen.Browse.route) },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimeBlue),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("مرور کاتالوگ", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = if (isTv) 150.dp else 135.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            itemsIndexed(state.items, key = { idx, item -> "${item.mediaKind}_${item.id}_${item.slug}_$idx" }) { _, item ->
                                Box {
                                    AzPosterCard(
                                        item = item,
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = {
                                            when (item.mediaKind) {
                                                AzMediaKind.MOVIE -> onOpenMovie(item.slug)
                                                AzMediaKind.SERIES -> onOpenSeries(item.slug)
                                                AzMediaKind.LIVE -> onOpenLive(item.slug)
                                            }
                                        }
                                    )
                                    IconButton(
                                        onClick = { viewModel.removeItem(item) },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.72f))
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "حذف از لیست",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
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
