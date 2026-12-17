package ir.azanten.app.presentation.screens.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
fun AzBrowseScreen(
    initialType: String? = null,
    initialCategoryId: Long? = null,
    initialSearch: String? = null,
    onNavigate: (String) -> Unit,
    onOpenMovie: (String) -> Unit,
    onOpenSeries: (String) -> Unit,
    onOpenLive: (String) -> Unit,
    viewModel: AzBrowseViewModel = hiltViewModel()
) {
    LaunchedEffect(initialType, initialCategoryId, initialSearch) {
        viewModel.initialize(initialType, initialCategoryId, initialSearch)
    }

    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val isTv = remember(context) { DeviceCapabilities.isTv(context) }

    var showGenreMenu by remember { mutableStateOf(false) }
    var showLangMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }

    AzAppScaffold(
        currentRoute = Screen.Browse.route,
        onNavigate = onNavigate
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(PrimeSurface)
                    .border(1.dp, BadgeOutline, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val pageTitle = when (state.selectedType) {
                        BrowseTypeFilter.MOVIE -> "فیلم‌های سینمایی"
                        BrowseTypeFilter.SERIES -> "سریال‌ها"
                        BrowseTypeFilter.LIVE -> "پخش‌های زنده"
                        BrowseTypeFilter.ALL -> "آرشیو فیلم، سریال و پخش زنده"
                    }
                    Text(pageTitle, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Black)
                    Text(
                        text = "${AzFormatters.toFaDigits(state.totalCount)} عنوان در دسترس",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }

                TextButton(onClick = { viewModel.resetFilters() }) {
                    Text("پاک کردن فیلترها", color = AzPrimaryLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Search Input (compact on phone & TV)
            if (!isTv) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = { viewModel.updateSearchQuery(it) },
                    placeholder = { Text("جستجو در عنوان...", color = TextTertiary, fontSize = 13.sp) },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { viewModel.applySearch() }) {
                            Icon(Icons.Default.Search, contentDescription = "جستجو", tint = PrimeBlue)
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { viewModel.applySearch() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimeBlue,
                        unfocusedBorderColor = BadgeOutline,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = PrimeSurface,
                        unfocusedContainerColor = PrimeSurface
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Filter Chips Row (Type + Genre + Language + Sort)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrowseTypeFilter.entries.forEach { t ->
                    FilterChip(
                        selected = state.selectedType == t,
                        onClick = { viewModel.setType(t) },
                        label = { Text(t.label, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimeBlue,
                            selectedLabelColor = Color.White,
                            containerColor = PrimeSurface,
                            labelColor = TextSecondary
                        )
                    )
                }

                // Genre dropdown
                Box {
                    FilterChip(
                        selected = state.selectedGenre != null,
                        onClick = { showGenreMenu = true },
                        label = { Text(state.selectedGenre?.name ?: "همه ژانرها", fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AzSecondary,
                            selectedLabelColor = Color.White,
                            containerColor = PrimeSurface,
                            labelColor = TextSecondary
                        )
                    )
                    DropdownMenu(
                        expanded = showGenreMenu,
                        onDismissRequest = { showGenreMenu = false },
                        containerColor = PrimeSurface
                    ) {
                        DropdownMenuItem(
                            text = { Text("همه ژانرها", color = TextPrimary) },
                            onClick = {
                                showGenreMenu = false
                                viewModel.setGenre(null)
                            }
                        )
                        state.genres.forEach { g ->
                            DropdownMenuItem(
                                text = { Text(g.name, color = TextPrimary) },
                                onClick = {
                                    showGenreMenu = false
                                    viewModel.setGenre(g)
                                }
                            )
                        }
                    }
                }

                // Language dropdown
                Box {
                    FilterChip(
                        selected = state.selectedLanguage != null,
                        onClick = { showLangMenu = true },
                        label = { Text(state.selectedLanguage?.name ?: "همه زبان‌ها", fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AzSecondary,
                            selectedLabelColor = Color.White,
                            containerColor = PrimeSurface,
                            labelColor = TextSecondary
                        )
                    )
                    DropdownMenu(
                        expanded = showLangMenu,
                        onDismissRequest = { showLangMenu = false },
                        containerColor = PrimeSurface
                    ) {
                        DropdownMenuItem(
                            text = { Text("همه زبان‌ها", color = TextPrimary) },
                            onClick = {
                                showLangMenu = false
                                viewModel.setLanguage(null)
                            }
                        )
                        state.languages.forEach { l ->
                            DropdownMenuItem(
                                text = { Text(l.name, color = TextPrimary) },
                                onClick = {
                                    showLangMenu = false
                                    viewModel.setLanguage(l)
                                }
                            )
                        }
                    }
                }

                // Sort dropdown
                Box {
                    FilterChip(
                        selected = state.selectedSort != BrowseSortOption.NEWEST,
                        onClick = { showSortMenu = true },
                        label = { Text(state.selectedSort.label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AzSecondary,
                            selectedLabelColor = Color.White,
                            containerColor = PrimeSurface,
                            labelColor = TextSecondary
                        )
                    )
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false },
                        containerColor = PrimeSurface
                    ) {
                        BrowseSortOption.entries.forEach { opt ->
                            DropdownMenuItem(
                                text = { Text(opt.label, color = TextPrimary) },
                                onClick = {
                                    showSortMenu = false
                                    viewModel.setSort(opt)
                                }
                            )
                        }
                    }
                }
            }

            // Results Grid
            when {
                state.isLoading -> AzLoadingState(Modifier.weight(1f))
                state.error != null -> AzErrorState(
                    message = state.error ?: "خطا",
                    onRetry = { viewModel.retry() },
                    modifier = Modifier.weight(1f)
                )
                state.items.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("موردی یافت نشد", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text("فیلترها را تغییر دهید یا عبارت دیگری جستجو کنید.", color = TextSecondary, fontSize = 13.sp)
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { viewModel.resetFilters() },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimeBlue)
                        ) {
                            Text("نمایش همه عناوین", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = if (isTv) 150.dp else 135.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        itemsIndexed(
                            items = state.items,
                            key = { idx, item -> "${item.mediaKind}_${item.id}_${item.slug}_$idx" }
                        ) { _, item ->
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
                        }

                        if (state.hasMore) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Button(
                                        onClick = { viewModel.loadMore() },
                                        enabled = !state.isLoadingMore,
                                        colors = ButtonDefaults.buttonColors(containerColor = PrimeSurfaceHigh),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        if (state.isLoadingMore) {
                                            CircularProgressIndicator(
                                                color = PrimeBlue,
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Text("بارگذاری موارد بیشتر", color = TextPrimary, fontWeight = FontWeight.Bold)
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
}
