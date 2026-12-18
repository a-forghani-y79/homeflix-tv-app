package ir.azanten.app.presentation.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import ir.azanten.app.data.local.LocalPlaybackEntry
import ir.azanten.app.data.remote.dto.AzMediaCardItem
import ir.azanten.app.data.remote.dto.AzMediaKind
import ir.azanten.app.data.remote.dto.AzSlideDto
import ir.azanten.app.data.remote.dto.ReferralMeDto
import ir.azanten.app.presentation.components.*
import ir.azanten.app.presentation.navigation.Screen
import ir.azanten.app.presentation.theme.*
import ir.azanten.app.util.AzFormatters

@Composable
fun AzHomeScreen(
    onNavigate: (String) -> Unit,
    onOpenMovie: (String) -> Unit,
    onOpenSeries: (String) -> Unit,
    onOpenLive: (String) -> Unit,
    onResumePlayback: (LocalPlaybackEntry) -> Unit,
    onOpenCategoryBrowse: (Long) -> Unit,
    viewModel: AzHomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateFlow.collectAsState()
    var resumedOnce by remember { mutableStateOf(false) }

    LaunchedEffect(lifecycleState) {
        if (lifecycleState == Lifecycle.State.RESUMED) {
            if (resumedOnce) {
                viewModel.refreshLightweight()
            }
            resumedOnce = true
        }
    }

    val successState = uiState as? AzHomeUiState.Success

    AzAppScaffold(
        currentRoute = Screen.Home.route,
        onNavigate = onNavigate,
        unreadNotifications = successState?.unreadNotifications ?: 0L,
        hasClaimableReward = successState?.hasClaimableReward == true
    ) { innerPadding ->
        when (val state = uiState) {
            is AzHomeUiState.Loading -> AzLoadingState(Modifier.padding(innerPadding))
            is AzHomeUiState.Error -> AzErrorState(
                message = state.message,
                onRetry = { viewModel.loadHome() },
                modifier = Modifier.padding(innerPadding)
            )
            is AzHomeUiState.Success -> {
                val onCardClick: (AzMediaCardItem) -> Unit = { item ->
                    when (item.mediaKind) {
                        AzMediaKind.MOVIE -> onOpenMovie(item.slug)
                        AzMediaKind.SERIES -> onOpenSeries(item.slug)
                        AzMediaKind.LIVE -> onOpenLive(item.slug)
                    }
                }
                val onSlideClick: (AzSlideDto) -> Unit = { slide ->
                    val slug = slide.slug.orEmpty()
                    when (slide.mediaType?.uppercase()) {
                        "LIVE" -> if (slug.isNotBlank()) onOpenLive(slug) else onNavigate(Screen.Live.route)
                        "SERIES" -> if (slug.isNotBlank()) onOpenSeries(slug) else onNavigate(Screen.Browse.createRoute("SERIES"))
                        else -> if (slug.isNotBlank()) onOpenMovie(slug) else onNavigate(Screen.Browse.createRoute("MOVIE"))
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(
                        top = if (state.slides.isNotEmpty()) 0.dp else 16.dp,
                        bottom = 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    // 1. Hero Featured Slider
                    if (state.slides.isNotEmpty()) {
                        item(key = "hero_slider") {
                            AzHeroSlider(
                                slides = state.slides,
                                deviceTier = state.deviceTier,
                                onSlideClick = onSlideClick
                            )
                        }
                    }

                    // 2. Continue Watching (local progress store)
                    if (state.continueWatching.isNotEmpty()) {
                        item(key = "continue_watching") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                AzSectionHeader(
                                    title = "ادامه تماشا",
                                    actionText = null
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(state.continueWatching, key = { it.key }) { entry ->
                                        ContinueWatchingEntryCard(
                                            entry = entry,
                                            onClick = { onResumePlayback(entry) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Live Channels Rail
                    if (state.liveItems.isNotEmpty()) {
                        item(key = "live_rail") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                AzSectionHeader(
                                    title = "پخش زنده اکنون",
                                    leadingDotColor = PrimeBlue,
                                    onActionClick = { onNavigate(Screen.Live.route) }
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    itemsIndexed(state.liveItems, key = { idx, item -> "live_${item.id}_${item.slug}_$idx" }) { _, item ->
                                        AzHorizontalCard(
                                            item = item,
                                            onClick = { onCardClick(item) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4. Compact Customer Club / Referral Promo Strip
                    state.referralInfo?.let { ref ->
                        item(key = "club_promo") {
                            ClubPromoBanner(
                                referral = ref,
                                hasClaimable = state.hasClaimableReward,
                                onClick = { onNavigate(Screen.Club.route) }
                            )
                        }
                    }

                    // 5. Latest Movies Rail
                    if (state.latestMovies.isNotEmpty()) {
                        item(key = "movies_rail") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                AzSectionHeader(
                                    title = "تازه‌های فیلم سینمایی",
                                    onActionClick = { onNavigate(Screen.Browse.createRoute("MOVIE")) }
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    itemsIndexed(state.latestMovies, key = { idx, item -> "movie_${item.id}_${item.slug}_$idx" }) { _, item ->
                                        AzPosterCard(item = item, onClick = { onCardClick(item) })
                                    }
                                }
                            }
                        }
                    }

                    // 6. Latest Series Rail
                    if (state.latestSeries.isNotEmpty()) {
                        item(key = "series_rail") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                AzSectionHeader(
                                    title = "تازه‌های سریال",
                                    onActionClick = { onNavigate(Screen.Browse.createRoute("SERIES")) }
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    itemsIndexed(state.latestSeries, key = { idx, item -> "series_${item.id}_${item.slug}_$idx" }) { _, item ->
                                        AzPosterCard(item = item, onClick = { onCardClick(item) })
                                    }
                                }
                            }
                        }
                    }

                    // 7. Dynamic Category Rails
                    itemsIndexed(state.categoryRails, key = { idx, rail -> "cat_${rail.id}_$idx" }) { _, rail ->
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            AzSectionHeader(
                                title = rail.name,
                                onActionClick = { onOpenCategoryBrowse(rail.id) }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                itemsIndexed(rail.items, key = { idx, item -> "cat_${rail.id}_${item.mediaKind}_${item.id}_${item.slug}_$idx" }) { _, item ->
                                    AzPosterCard(item = item, onClick = { onCardClick(item) })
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
private fun ClubPromoBanner(
    referral: ReferralMeDto,
    hasClaimable: Boolean,
    onClick: () -> Unit
) {
    val nextMission = referral.missions.orEmpty().firstOrNull { !it.isRewardClaimed }
    var isFocused by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(PrimeSurface, PrimeBlue.copy(alpha = 0.16f))
                )
            )
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) RatingGold else PrimeBlue.copy(alpha = 0.35f),
                shape = RoundedCornerShape(16.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(RatingGold.copy(alpha = 0.18f))
                .border(1.dp, RatingGold.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = RatingGold)
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = if (hasClaimable)
                    "پاداش اشتراک رایگان شما آماده دریافت است!"
                else
                    "دوستانت را دعوت کن، اشتراک رایگان هدیه بگیر",
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            val missionPart = if (nextMission != null) {
                " • ${AzFormatters.toFaDigits(referral.qualifiedInvites)} / ${AzFormatters.toFaDigits(nextMission.requiredInvites)} دعوت تا ${AzFormatters.toFaDigits(nextMission.rewardDurationDays)} روز رایگان"
            } else ""
            Text(
                text = "کد معرف: ${referral.referralCode.orEmpty().ifBlank { "..." }}$missionPart",
                color = TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        AzPrimaryButton(
            onClick = onClick,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = if (hasClaimable) "دریافت" else "باشگاه",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ContinueWatchingEntryCard(
    entry: LocalPlaybackEntry,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val progress = if (entry.durationSeconds > 0) {
        (entry.positionSeconds.toFloat() / entry.durationSeconds.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Box(
        modifier = Modifier
            .width(220.dp)
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(14.dp))
            .background(PrimeSurface)
            .border(
                width = if (isFocused) 2.5.dp else 1.dp,
                color = if (isFocused) PrimeBlue else BadgeOutline,
                shape = RoundedCornerShape(14.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = entry.posterUrl,
            contentDescription = entry.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(38.dp)
                .clip(RoundedCornerShape(19.dp))
                .background(PrimeBlue.copy(alpha = 0.9f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = "ادامه", tint = Color.White)
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = entry.title,
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            LinearProgressIndicator(
                progress = { progress },
                color = PrimeBlue,
                trackColor = Color.White.copy(alpha = 0.25f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
            )
        }
    }
}
