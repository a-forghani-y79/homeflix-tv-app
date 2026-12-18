package ir.azanten.app.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ir.azanten.app.R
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
        Image(
            painter = painterResource(id = R.drawable.az_anten_logo),
            contentDescription = "آذآنتن",
            modifier = Modifier
                .size(34.dp)
                .padding(bottom = 4.dp)
        )
        items.forEach { item ->
            val interactionSource = remember { MutableInteractionSource() }
            val isActive by rememberAzActiveState(interactionSource)
            val isSelected = selectedRoute == item.route ||
                (item.route == Screen.Browse.route && selectedRoute.startsWith("browse"))
            val scale by animateFloatAsState(
                targetValue = if (isActive) 1.18f else 1f,
                animationSpec = tween(150),
                label = "tv_nav_scale"
            )
            val bgColor by animateColorAsState(
                targetValue = when {
                    isSelected -> PrimeBlue
                    isActive -> Color.White.copy(alpha = 0.24f)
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
                        width = if (isActive) 2.dp else 0.dp,
                        color = if (isActive) Color.White else Color.Transparent,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null
                    ) { onNavigate(item.route) },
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
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.clickable { onNavigate(Screen.Home.route) }
        ) {
            Image(
                painter = painterResource(id = R.drawable.az_anten_logo),
                contentDescription = "آذآنتن",
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = "آذآنتن",
                color = PrimeBlue,
                fontSize = 21.sp,
                fontWeight = FontWeight.Black
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AzFocusableIconButton(
                onClick = { onNavigate(Screen.Search.route) },
                contentDescription = "جستجو",
                icon = Icons.Default.Search
            )

            Box {
                AzFocusableIconButton(
                    onClick = { onNavigate(Screen.Club.route) },
                    contentDescription = "باشگاه مشتریان",
                    icon = Icons.Default.CardGiftcard,
                    iconTint = RatingGold
                )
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
                AzFocusableIconButton(
                    onClick = { onNavigate(Screen.Notifications.route) },
                    contentDescription = "اعلانات",
                    icon = Icons.Default.Notifications
                )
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

            AzFocusableIconButton(
                onClick = { onNavigate(Screen.Profile.route) },
                contentDescription = "پروفایل",
                icon = Icons.Default.Person
            )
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
            AzGhostButton(
                onClick = onActionClick,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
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
    val interactionSource = remember { MutableInteractionSource() }
    val isActive by rememberAzActiveState(interactionSource)
    val scale by animateFloatAsState(
        targetValue = if (isActive) 1.06f else 1f,
        animationSpec = tween(150),
        label = "poster_scale"
    )

    Column(
        modifier = modifier
            .width(142.dp)
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(11f / 16f)
                .clip(RoundedCornerShape(14.dp))
                .background(PrimeSurface)
                .border(
                    width = if (isActive) 2.5.dp else 1.dp,
                    color = if (isActive) Color.White else BadgeOutline,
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
            color = if (isActive) AzPrimaryLight else TextPrimary,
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
    val interactionSource = remember { MutableInteractionSource() }
    val isActive by rememberAzActiveState(interactionSource)
    val scale by animateFloatAsState(
        targetValue = if (isActive) 1.04f else 1f,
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
                width = if (isActive) 2.5.dp else 1.dp,
                color = if (isActive) Color.White else BadgeOutline,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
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
    val heroInteractionSource = remember { MutableInteractionSource() }
    val isActive by rememberAzActiveState(heroInteractionSource)

    val heroHeight = when (deviceTier) {
        AzImageResolver.DeviceTier.TV -> 440.dp
        AzImageResolver.DeviceTier.TABLET -> 340.dp
        AzImageResolver.DeviceTier.PHONE -> 290.dp
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heroHeight)
            .background(PrimeSurface)
            .then(
                if (isActive) {
                    Modifier.border(width = 3.dp, color = Color.White)
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = heroInteractionSource,
                indication = ripple()
            ) { onSlideClick(slide) }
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
                            PrimeBg.copy(alpha = 0.35f),
                            PrimeBg
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(if (deviceTier == AzImageResolver.DeviceTier.TV) 0.65f else 0.92f)
                .padding(
                    horizontal = if (deviceTier == AzImageResolver.DeviceTier.TV) 28.dp else 20.dp,
                    vertical = 22.dp
                ),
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
                AzPrimaryButton(
                    onClick = { onSlideClick(slide) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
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
fun rememberAzActiveState(interactionSource: MutableInteractionSource): State<Boolean> {
    val focused by interactionSource.collectIsFocusedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()
    return rememberUpdatedState(focused || hovered)
}

@Composable
fun AzPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = PrimeBlue,
    focusedContainerColor: Color = Color(0xFFE21B1B),
    shape: Shape = RoundedCornerShape(14.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val active by rememberAzActiveState(interactionSource)
    val scale by animateFloatAsState(
        targetValue = if (active && enabled) 1.035f else 1f,
        animationSpec = tween(130),
        label = "az_primary_scale"
    )
    val bg by animateColorAsState(
        targetValue = when {
            !enabled -> PrimeSurfaceHigh
            active -> focusedContainerColor
            else -> containerColor
        },
        animationSpec = tween(130),
        label = "az_primary_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            !enabled -> BadgeOutline
            active -> Color.White
            else -> Color.White.copy(alpha = 0.22f)
        },
        animationSpec = tween(130),
        label = "az_primary_border"
    )

    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = shape,
        contentPadding = contentPadding,
        border = BorderStroke(if (active && enabled) 2.5.dp else 1.dp, borderColor),
        colors = ButtonDefaults.buttonColors(
            containerColor = bg,
            contentColor = Color.White,
            disabledContainerColor = PrimeSurfaceHigh,
            disabledContentColor = TextTertiary
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = if (active && enabled) 8.dp else 2.dp
        ),
        modifier = modifier.graphicsLayer(scaleX = scale, scaleY = scale),
        content = content
    )
}

@Composable
fun AzSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = PrimeSurfaceHigh,
    focusedContainerColor: Color = AzSurfaceElevated,
    shape: Shape = RoundedCornerShape(14.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val active by rememberAzActiveState(interactionSource)
    val scale by animateFloatAsState(
        targetValue = if (active && enabled) 1.035f else 1f,
        animationSpec = tween(130),
        label = "az_secondary_scale"
    )
    val bg by animateColorAsState(
        targetValue = if (active && enabled) focusedContainerColor else containerColor,
        animationSpec = tween(130),
        label = "az_secondary_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (active && enabled) Color.White else BadgeOutline,
        animationSpec = tween(130),
        label = "az_secondary_border"
    )

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = shape,
        contentPadding = contentPadding,
        border = BorderStroke(if (active && enabled) 2.5.dp else 1.2.dp, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = bg,
            contentColor = TextPrimary,
            disabledContainerColor = PrimeSurface,
            disabledContentColor = TextTertiary
        ),
        modifier = modifier.graphicsLayer(scaleX = scale, scaleY = scale),
        content = content
    )
}

@Composable
fun AzGhostButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(12.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val active by rememberAzActiveState(interactionSource)
    val scale by animateFloatAsState(
        targetValue = if (active && enabled) 1.035f else 1f,
        animationSpec = tween(130),
        label = "az_ghost_scale"
    )
    val bg by animateColorAsState(
        targetValue = if (active && enabled) PrimeSurfaceHigh else Color.Transparent,
        animationSpec = tween(130),
        label = "az_ghost_bg"
    )

    TextButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = shape,
        contentPadding = contentPadding,
        border = if (active && enabled) BorderStroke(2.dp, Color.White) else null,
        colors = ButtonDefaults.textButtonColors(
            containerColor = bg,
            contentColor = if (active) Color.White else TextSecondary,
            disabledContentColor = TextTertiary
        ),
        modifier = modifier.graphicsLayer(scaleX = scale, scaleY = scale),
        content = content
    )
}

@Composable
fun AzFocusableIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 40.dp,
    iconSize: androidx.compose.ui.unit.Dp = 20.dp,
    containerColor: Color = PrimeSurface,
    focusedContainerColor: Color = PrimeBlue,
    iconTint: Color = TextPrimary,
    focusedIconTint: Color = Color.White,
    shape: Shape = RoundedCornerShape(12.dp),
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val active by rememberAzActiveState(interactionSource)
    val scale by animateFloatAsState(
        targetValue = if (active && enabled) 1.08f else 1f,
        animationSpec = tween(130),
        label = "az_icon_scale"
    )
    val bg by animateColorAsState(
        targetValue = if (active && enabled) focusedContainerColor else containerColor,
        animationSpec = tween(130),
        label = "az_icon_bg"
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .clip(shape)
            .background(bg)
            .border(
                width = if (active && enabled) 2.dp else 1.dp,
                color = if (active && enabled) Color.White else Color.White.copy(alpha = 0.14f),
                shape = shape
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple()
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) focusedIconTint else iconTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun AzFocusableFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    selectedContainerColor: Color = PrimeBlue,
    containerColor: Color = PrimeSurface
) {
    val interactionSource = remember { MutableInteractionSource() }
    val active by rememberAzActiveState(interactionSource)
    val scale by animateFloatAsState(
        targetValue = if (active) 1.05f else 1f,
        animationSpec = tween(130),
        label = "az_chip_scale"
    )

    FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        interactionSource = interactionSource,
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = if (active) Color.White else BadgeOutline,
            selectedBorderColor = if (active) Color.White else Color.White.copy(alpha = 0.35f),
            borderWidth = if (active) 2.dp else 1.dp,
            selectedBorderWidth = if (active) 2.5.dp else 1.dp
        ),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = selectedContainerColor,
            selectedLabelColor = Color.White,
            containerColor = if (active) AzSurfaceElevated else containerColor,
            labelColor = if (active) Color.White else TextSecondary
        ),
        modifier = modifier.graphicsLayer(scaleX = scale, scaleY = scale)
    )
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
        AzPrimaryButton(onClick = onRetry) {
            Text("تلاش مجدد", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}
