package ir.azanten.app.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ir.azanten.app.data.remote.dto.AzMediaCardItem
import ir.azanten.app.data.remote.dto.AzMediaKind
import ir.azanten.app.data.remote.dto.AzSlideDto
import ir.azanten.app.presentation.navigation.Screen
import ir.azanten.app.presentation.theme.*
import ir.azanten.app.util.AzFormatters
import ir.azanten.app.util.AzImageResolver
import ir.azanten.app.util.AzImageResolver.bannerFor
import ir.azanten.app.util.DeviceCapabilities
import kotlinx.coroutines.delay

/**
 * Dual-mode adaptive shell matching app.azanten.ir:
 * - Android TV: Left/Start compact D-pad side rail with full destinations.
 * - Phone / Tablet: Top header (logo, search, notifications, profile) + bottom nav bar.
 */
@Composable
fun AzAppScaffold(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    unreadNotifications: Long = 0L,
    hasClaimableReward: Boolean = false,
    content: @Composable (PaddingValues) -> Unit
) {
    val context = LocalContext.current
    val isTv = remember(context) { DeviceCapabilities.isTv(context) }

    if (isTv) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(PrimeBg)
        ) {
            AzTvSideRail(
                selectedRoute = currentRoute,
                onNavigate = onNavigate,
                unreadNotifications = unreadNotifications,
                hasClaimableReward = hasClaimableReward
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                content(PaddingValues(0.dp))
            }
        }
    } else {
        Scaffold(
            containerColor = PrimeBg,
            topBar = {
                AzMobileTopBar(
                    onNavigate = onNavigate,
                    unreadNotifications = unreadNotifications,
                    hasClaimableReward = hasClaimableReward
                )
            },
            bottomBar = {
                AzMobileBottomBar(
                    selectedRoute = currentRoute,
                    onNavigate = onNavigate
                )
            },
            content = content
        )
    }
}

private data class AzNavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
private fun AzTvSideRail(
    selectedRoute: String,
    onNavigate: (String) -> Unit,
    unreadNotifications: Long,
    hasClaimableReward: Boolean
) {
    val items = remember {
        listOf(
            AzNavDestination(Screen.Search.route, "جستجو", Icons.Default.Search),
            AzNavDestination(Screen.Home.route, "خانه", Icons.Default.Home),
            AzNavDestination(Screen.Browse.route, "آرشیو", Icons.Default.VideoLibrary),
            AzNavDestination(Screen.Live.route, "پخش زنده", Icons.Default.LiveTv),
            AzNavDestination(Screen.MyList.route, "لیست من", Icons.Default.Bookmark),
            AzNavDestination(Screen.Club.route, "باشگاه", Icons.Default.CardGiftcard),
            AzNavDestination(Screen.Subscriptions.route, "اشتراک", Icons.Default.WorkspacePremium),
            AzNavDestination(Screen.Notifications.route, "اعلانات", Icons.Default.Notifications),
            AzNavDestination(Screen.Profile.route, "حساب کاربری", Icons.Default.Person)
        )
    }

    Column(
        modifier = Modifier
            .width(64.dp)
            .fillMaxHeight()
            .background(PrimeBgDeep.copy(alpha = 0.96f))
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        items.forEach { item ->
            var isFocused by remember { mutableStateOf(false) }
            val isSelected = selectedRoute == item.route ||
                (item.route == Screen.Browse.route && selectedRoute.startsWith("browse"))
            val scale by animateFloatAsState(
                targetValue = if (isFocused) 1.2f else 1f,
                animationSpec = tween(150),
                label = "tv_nav_scale"
            )
            val bgColor by animateColorAsState(
                targetValue = when {
                    isSelected -> PrimeBlue
                    isFocused -> Color.White.copy(alpha = 0.22f)
                    else -> Color.Transparent
                },
                label = "tv_nav_bg"
            )

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .graphicsLayer(scaleX = scale, scaleY = scale)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bgColor)
                    .border(
                        width = if (isFocused) 1.5.dp else 0.dp,
                        color = if (isFocused) Color.White else Color.Transparent,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .onFocusChanged { isFocused = it.isFocused }
                    .focusable()
                    .clickable { onNavigate(item.route) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.label,
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
                if (item.route == Screen.Notifications.route && unreadNotifications > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(RatingGold)
                    )
                }
                if (item.route == Screen.Club.route && hasClaimableReward) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(SuccessGreen)
                    )
                }
            }
        }
    }
}

@Composable
private fun AzMobileTopBar(
    onNavigate: (String) -> Unit,
    unreadNotifications: Long,
    hasClaimableReward: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(PrimeBgDeep.copy(alpha = 0.94f))
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "آذآنتن",
            color = PrimeBlue,
            fontSize = 22.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.clickable { onNavigate(Screen.Home.route) }
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = { onNavigate(Screen.Search.route) },
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PrimeSurface)
            ) {
                Icon(Icons.Default.Search, contentDescription = "جستجو", tint = TextPrimary)
            }

            Box {
                IconButton(
                    onClick = { onNavigate(Screen.Club.route) },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(PrimeSurface)
                ) {
                    Icon(Icons.Default.CardGiftcard, contentDescription = "باشگاه مشتریان", tint = RatingGold)
                }
                if (hasClaimableReward) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(PrimeBlue)
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { onNavigate(Screen.Notifications.route) },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(PrimeSurface)
                ) {
                    Icon(Icons.Default.Notifications, contentDescription = "اعلانات", tint = TextPrimary)
                }
                if (unreadNotifications > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(PrimeBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = AzFormatters.toFaDigits(unreadNotifications.coerceAtMost(99)),
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            IconButton(
                onClick = { onNavigate(Screen.Profile.route) },
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PrimeSurface)
            ) {
                Icon(Icons.Default.Person, contentDescription = "پروفایل", tint = TextPrimary)
            }
        }
    }
}

@Composable
private fun AzMobileBottomBar(
    selectedRoute: String,
    onNavigate: (String) -> Unit
) {
    val navItems = remember {
        listOf(
            AzNavDestination(Screen.Home.route, "خانه", Icons.Default.Home),
            AzNavDestination(Screen.Browse.route, "آرشیو", Icons.Default.VideoLibrary),
            AzNavDestination(Screen.Live.route, "پخش زنده", Icons.Default.LiveTv),
            AzNavDestination(Screen.MyList.route, "لیست من", Icons.Default.Bookmark),
            AzNavDestination(Screen.Subscriptions.route, "اشتراک", Icons.Default.WorkspacePremium)
        )
    }

    NavigationBar(
        containerColor = PrimeBgDeep,
        contentColor = TextPrimary,
        tonalElevation = 8.dp
    ) {
        navItems.forEach { item ->
            val selected = selectedRoute == item.route ||
                (item.route == Screen.Browse.route && selectedRoute.startsWith("browse"))
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(item.route) },
                icon = { Icon(item.icon, contentDescription = item.label) },
                label = {
                    Text(
                        text = item.label,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = AzPrimaryLight,
                    indicatorColor = PrimeBlue,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextTertiary
                )
            )
        }
    }
}

@Composable
fun AzSectionHeader(
    title: String,
    actionText: String? = "مشاهده همه",
    onActionClick: (() -> Unit)? = null,
    leadingDotColor: Color? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (leadingDotColor != null) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(leadingDotColor)
                )
            }
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black
            )
        }
        if (actionText != null && onActionClick != null) {
            TextButton(onClick = onActionClick) {
                Text(
                    text = actionText,
                    color = AzPrimaryLight,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Vertical 11:16 poster card matching MovieCardVertical.vue
 */
@Composable
fun AzPosterCard(
    item: AzMediaCardItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.06f else 1f,
        animationSpec = tween(150),
        label = "poster_scale"
    )

    Column(
        modifier = modifier
            .width(142.dp)
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(11f / 16f)
                .clip(RoundedCornerShape(14.dp))
                .background(PrimeSurface)
                .border(
                    width = if (isFocused) 2.5.dp else 1.dp,
                    color = if (isFocused) PrimeBlue else BadgeOutline,
                    shape = RoundedCornerShape(14.dp)
                )
        ) {
            AsyncImage(
                model = item.posterUrl ?: item.bannerUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Bottom gradient for genre & rating
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(64.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                        )
                    )
            )

            // Age badge (top-start in RTL)
            val ageText = AzFormatters.formatAgeClass(item.ageClass)
            if (ageText.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(PrimeBlue)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(text = ageText, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Coming soon badge
            if (item.status == "COMING_SOON") {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(RatingGold)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(text = "بزودی", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Genre & rating row
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val firstGenre = item.genres.firstOrNull()?.name
                if (!firstGenre.isNullOrBlank()) {
                    Text(
                        text = firstGenre,
                        color = TextPrimary,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clip(RoundedCornerShape(8.dp))
                            .background(AzSurfaceElevated.copy(alpha = 0.85f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                } else {
                    Spacer(Modifier.width(1.dp))
                }

                val ratingText = AzFormatters.formatRating(item.imdbRating)
                if (ratingText.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.65f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint = RatingGold,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(text = ratingText, color = RatingGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        Text(
            text = item.title,
            color = if (isFocused) AzPrimaryLight else TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Horizontal 16:10 card matching MovieCardHorizontal.vue (ideal for Live channels)
 */
@Composable
fun AzHorizontalCard(
    item: AzMediaCardItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.04f else 1f,
        animationSpec = tween(150),
        label = "horiz_scale"
    )

    Box(
        modifier = modifier
            .width(260.dp)
            .aspectRatio(16f / 10f)
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .clip(RoundedCornerShape(16.dp))
            .background(PrimeSurface)
            .border(
                width = if (isFocused) 2.5.dp else 1.dp,
                color = if (isFocused) PrimeBlue else BadgeOutline,
                shape = RoundedCornerShape(16.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = item.bannerUrl ?: item.posterUrl,
            contentDescription = item.title,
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

        if (item.mediaKind == AzMediaKind.LIVE) {
            val stateLabel = when (item.liveState?.uppercase()) {
                "LIVE" -> "پخش زنده"
                "UPCOMING" -> "به‌زودی"
                else -> "رویداد"
            }
            val badgeBg = if (item.liveState?.uppercase() == "LIVE") PrimeBlue else AzSecondary
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(badgeBg)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                )
                Text(text = stateLabel, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Text(
                text = item.title,
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!item.subTitle.isNullOrBlank()) {
                Text(
                    text = item.subTitle,
                    color = TextSecondary.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Hero featured slide carousel matching app.azanten.ir/src/pages/Home/index.vue
 */
@Composable
fun AzHeroSlider(
    slides: List<AzSlideDto>,
    deviceTier: AzImageResolver.DeviceTier,
    onSlideClick: (AzSlideDto) -> Unit,
    modifier: Modifier = Modifier
) {
    if (slides.isEmpty()) return

    var currentIndex by remember(slides) { mutableIntStateOf(0) }
    LaunchedEffect(slides) {
        if (slides.size > 1) {
            while (true) {
                delay(6000)
                currentIndex = (currentIndex + 1) % slides.size
            }
        }
    }

    val slide = slides[currentIndex.coerceIn(slides.indices)]
    val bannerUrl = slide.bannerFor(deviceTier)
    var isFocused by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (deviceTier == AzImageResolver.DeviceTier.TV) 380.dp else 260.dp)
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(PrimeSurface)
            .border(
                width = if (isFocused) 2.5.dp else 1.dp,
                color = if (isFocused) PrimeBlue else BadgeOutline,
                shape = RoundedCornerShape(22.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable { onSlideClick(slide) }
    ) {
        AsyncImage(
            model = bannerUrl,
            contentDescription = slide.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            PrimeBg.copy(alpha = 0.4f),
                            PrimeBg.copy(alpha = 0.95f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(if (deviceTier == AzImageResolver.DeviceTier.TV) 0.65f else 0.92f)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val mediaLabel = when (slide.mediaType?.uppercase()) {
                    "LIVE" -> "پخش زنده"
                    "SERIES" -> "سریال"
                    else -> "فیلم"
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(PrimeBlue)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(mediaLabel, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                val ratingText = AzFormatters.formatRating(slide.imdbRating)
                if (ratingText.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = RatingGold, modifier = Modifier.size(14.dp))
                        Text(ratingText, color = RatingGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                val ageText = AzFormatters.formatAgeClass(slide.ageClass)
                if (ageText.isNotEmpty()) {
                    Text(
                        text = ageText,
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = slide.title,
                color = TextPrimary,
                fontSize = if (deviceTier == AzImageResolver.DeviceTier.TV) 26.sp else 20.sp,
                fontWeight = FontWeight.Black,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (!slide.description.isNullOrBlank()) {
                Text(
                    text = slide.description,
                    color = TextSecondary.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Button(
                    onClick = { onSlideClick(slide) },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimeBlue),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تماشا و جزئیات", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                if (slides.size > 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        slides.forEachIndexed { idx, _ ->
                            Box(
                                modifier = Modifier
                                    .height(6.dp)
                                    .width(if (idx == currentIndex) 20.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(if (idx == currentIndex) PrimeBlue else Color.White.copy(alpha = 0.35f))
                                    .clickable { currentIndex = idx }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AzLoadingState(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = PrimeBlue)
    }
}

@Composable
fun AzErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = message, color = TextSecondary, fontSize = 15.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = PrimeBlue),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("تلاش مجدد", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}
