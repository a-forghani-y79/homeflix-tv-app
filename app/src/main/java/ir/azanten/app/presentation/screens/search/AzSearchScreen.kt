package ir.azanten.app.presentation.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import ir.azanten.app.data.remote.dto.AzMediaCardItem
import ir.azanten.app.data.remote.dto.AzMediaKind
import ir.azanten.app.presentation.components.AzAppScaffold
import ir.azanten.app.presentation.components.AzLoadingState
import ir.azanten.app.presentation.components.AzPosterCard
import ir.azanten.app.presentation.navigation.Screen
import ir.azanten.app.presentation.screens.browse.BrowseTypeFilter
import ir.azanten.app.presentation.theme.*
import ir.azanten.app.util.AzFormatters
import ir.azanten.app.util.DeviceCapabilities

@Composable
fun AzSearchScreen(
    onNavigate: (String) -> Unit,
    onOpenMovie: (String) -> Unit,
    onOpenSeries: (String) -> Unit,
    onOpenLive: (String) -> Unit,
    viewModel: AzSearchViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val isTv = remember(context) { DeviceCapabilities.isTv(context) }

    val onItemClick: (AzMediaCardItem) -> Unit = { item ->
        when (item.mediaKind) {
            AzMediaKind.MOVIE -> onOpenMovie(item.slug)
            AzMediaKind.SERIES -> onOpenSeries(item.slug)
            AzMediaKind.LIVE -> onOpenLive(item.slug)
        }
    }

    AzAppScaffold(
        currentRoute = Screen.Search.route,
        onNavigate = onNavigate
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Search Box
            OutlinedTextField(
                value = state.query,
                onValueChange = { viewModel.onQueryChanged(it) },
                placeholder = { Text("جستجوی فیلم، سریال، انیمیشن، پخش زنده یا ژانر...", color = TextTertiary, fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = PrimeBlue) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onQueryChanged("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "پاک کردن", tint = TextSecondary)
                        }
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimeBlue,
                    unfocusedBorderColor = BadgeOutline,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = PrimeSurface,
                    unfocusedContainerColor = PrimeSurface
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Type Filter Tabs with Result Counts
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabs = listOf(
                    BrowseTypeFilter.ALL to state.allResults.size,
                    BrowseTypeFilter.MOVIE to state.movieResults.size,
                    BrowseTypeFilter.SERIES to state.seriesResults.size,
                    BrowseTypeFilter.LIVE to state.liveResults.size
                )
                tabs.forEach { (tab, count) ->
                    val countSuffix = if (state.query.isNotBlank()) " (${AzFormatters.toFaDigits(count)})" else ""
                    FilterChip(
                        selected = state.activeTab == tab,
                        onClick = { viewModel.setTab(tab) },
                        label = { Text("${tab.label}$countSuffix", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimeBlue,
                            selectedLabelColor = Color.White,
                            containerColor = PrimeSurface,
                            labelColor = TextSecondary
                        )
                    )
                }
            }

            when {
                state.isLoading -> AzLoadingState(Modifier.weight(1f))

                state.query.isBlank() -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text("جستجوهای پرطرفدار", color = TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            viewModel.popularTags.forEach { tag ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(PrimeSurface)
                                        .border(1.dp, BadgeOutline, RoundedCornerShape(10.dp))
                                        .clickable { viewModel.applyTag(tag) }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(tag, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }

                        if (state.featuredSuggestions.isNotEmpty()) {
                            Text("پیشنهادهای ویژه برای تماشا", color = TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = if (isTv) 150.dp else 135.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                itemsIndexed(state.featuredSuggestions, key = { idx, item -> "sug_${item.id}_$idx" }) { _, item ->
                                    AzPosterCard(
                                        item = item,
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = { onItemClick(item) }
                                    )
                                }
                            }
                        }
                    }
                }

                state.filteredResults.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "نتیجه‌ای برای «${state.query}» پیدا نشد",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("لطفاً املای کلمات را بررسی کنید یا عبارت دیگری وارد نمایید.", color = TextSecondary, fontSize = 12.sp)
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = if (isTv) 150.dp else 135.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        itemsIndexed(state.filteredResults, key = { idx, item -> "${item.mediaKind}_${item.id}_${item.slug}_$idx" }) { _, item ->
                            AzPosterCard(
                                item = item,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onItemClick(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}
