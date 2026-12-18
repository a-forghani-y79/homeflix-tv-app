package ir.azanten.app.presentation.screens.player

import android.view.KeyEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.TrackGroup
import androidx.media3.ui.AspectRatioFrameLayout
import ir.azanten.app.presentation.components.AzFocusableIconButton
import ir.azanten.app.presentation.components.AzPrimaryButton
import ir.azanten.app.presentation.components.rememberAzActiveState
import ir.azanten.app.presentation.theme.*
import kotlin.math.roundToInt

internal data class VideoQualityOption(
    val label: String,
    val height: Int,
    val trackGroup: TrackGroup?,
    val trackIndices: List<Int>,
    val isSelected: Boolean
)

internal data class MediaTrackOption(
    val label: String,
    val trackGroup: TrackGroup?,
    val trackIndex: Int,
    val isSelected: Boolean
)

internal enum class PlayerResizeOption(val mode: Int, val label: String) {
    FIT(AspectRatioFrameLayout.RESIZE_MODE_FIT, "اصلی"),
    ZOOM(AspectRatioFrameLayout.RESIZE_MODE_ZOOM, "تمام‌صفحه"),
    FILL(AspectRatioFrameLayout.RESIZE_MODE_FILL, "کشیده")
}

internal enum class PlayerSettingsTab {
    QUALITY, SUBTITLE, AUDIO, SPEED
}

internal enum class GestureHudType {
    BRIGHTNESS, VOLUME, SEEK_FORWARD, SEEK_BACKWARD
}

internal data class GestureHudState(
    val type: GestureHudType,
    val valuePercent: Int = 0,
    val seekLabel: String = ""
)

@Composable
internal fun PlayerGestureHud(
    hud: GestureHudState?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = hud != null,
        enter = fadeIn() + scaleIn(initialScale = 0.9f),
        exit = fadeOut() + scaleOut(targetScale = 0.9f),
        modifier = modifier
    ) {
        if (hud != null) {
            val icon: ImageVector
            val text: String
            when (hud.type) {
                GestureHudType.BRIGHTNESS -> {
                    icon = Icons.Default.Brightness6
                    text = "${hud.valuePercent}%"
                }
                GestureHudType.VOLUME -> {
                    icon = if (hud.valuePercent == 0) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp
                    text = "${hud.valuePercent}%"
                }
                GestureHudType.SEEK_FORWARD -> {
                    icon = Icons.Default.Forward10
                    text = hud.seekLabel
                }
                GestureHudType.SEEK_BACKWARD -> {
                    icon = Icons.Default.Replay10
                    text = hud.seekLabel
                }
            }
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
                Text(text, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                if (hud.type == GestureHudType.BRIGHTNESS || hud.type == GestureHudType.VOLUME) {
                    Box(
                        modifier = Modifier
                            .width(96.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.25f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((hud.valuePercent / 100f).coerceIn(0f, 1f))
                                .clip(CircleShape)
                                .background(PrimeBlue)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PlayerTopBar(
    title: String,
    subtitle: String?,
    isLive: Boolean,
    qualityLabel: String,
    resizeOption: PlayerResizeOption,
    speed: Float,
    hasAudioOrSubtitle: Boolean,
    onBack: () -> Unit,
    onCycleResize: () -> Unit,
    onToggleLock: () -> Unit,
    onOpenSettings: (PlayerSettingsTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            AzFocusableIconButton(
                onClick = onBack,
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "بازگشت",
                size = 40.dp,
                shape = CircleShape,
                containerColor = Color.Black.copy(alpha = 0.48f)
            )

            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isLive) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(PrimeBlue)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text("زنده", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            PlayerActionChip(
                icon = Icons.Default.Tune,
                label = qualityLabel,
                onClick = { onOpenSettings(PlayerSettingsTab.QUALITY) }
            )

            if (hasAudioOrSubtitle) {
                PlayerActionChip(
                    icon = Icons.Default.Subtitles,
                    label = "صدا و زیرنویس",
                    onClick = { onOpenSettings(PlayerSettingsTab.SUBTITLE) }
                )
            }

            if (!isLive) {
                PlayerActionChip(
                    icon = Icons.Default.Speed,
                    label = "${speed}x",
                    onClick = { onOpenSettings(PlayerSettingsTab.SPEED) }
                )
            }

            PlayerActionChip(
                icon = Icons.Default.AspectRatio,
                label = resizeOption.label,
                onClick = onCycleResize
            )

            AzFocusableIconButton(
                onClick = onToggleLock,
                icon = Icons.Default.LockOpen,
                contentDescription = "قفل صفحه",
                size = 38.dp,
                iconSize = 18.dp,
                shape = CircleShape,
                containerColor = Color.Black.copy(alpha = 0.48f)
            )
        }
    }
}

@Composable
private fun PlayerActionChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val active by rememberAzActiveState(interactionSource)

    Row(
        modifier = Modifier
            .graphicsLayer(scaleX = if (active) 1.05f else 1f, scaleY = if (active) 1.05f else 1f)
            .clip(RoundedCornerShape(999.dp))
            .background(if (active) PrimeBlue.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.48f))
            .border(
                width = if (active) 2.dp else 1.dp,
                color = if (active) Color.White else Color.White.copy(alpha = 0.16f),
                shape = RoundedCornerShape(999.dp)
            )
            .clickable(interactionSource = interactionSource, indication = ripple(), onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
internal fun SmoothPlayerSeekBar(
    positionMs: Long,
    bufferedMs: Long,
    durationMs: Long,
    isLive: Boolean,
    showNextEpisode: Boolean,
    onScrubStart: () -> Unit,
    onSeekCommit: (Long) -> Unit,
    onSeekRelative: (Long) -> Unit = {},
    onTogglePlayPause: () -> Unit = {},
    onPlayNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isLive || durationMs <= 0L) {
        if (showNextEpisode) {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.End
            ) {
                NextEpisodeButton(onPlayNext)
            }
        }
        return
    }

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubMs by remember { mutableLongStateOf(positionMs) }
    var barWidthPx by remember { mutableIntStateOf(1) }
    val seekInteractionSource = remember { MutableInteractionSource() }
    val isSeekActive by rememberAzActiveState(seekInteractionSource)

    val highlightBar = isScrubbing || isSeekActive
    val displayedPosMs = if (isScrubbing) scrubMs else positionMs
    val progressFraction = (displayedPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    val bufferedFraction = (bufferedMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            if (highlightBar) {
                Box(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                    Box(
                        modifier = Modifier
                            .offset {
                                val x = (barWidthPx * progressFraction - 34f)
                                    .coerceIn(0f, (barWidthPx - 68f).coerceAtLeast(0f))
                                IntOffset(x.roundToInt(), 0)
                            }
                            .clip(RoundedCornerShape(8.dp))
                            .background(PrimeSurface.copy(alpha = 0.95f))
                            .border(1.5.dp, if (isSeekActive) Color.White else PrimeBlue, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = formatPlayerTime(displayedPosMs),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .focusable(interactionSource = seekInteractionSource)
                    .onPreviewKeyEvent { keyEvent ->
                        if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (keyEvent.nativeKeyEvent.keyCode) {
                            KeyEvent.KEYCODE_DPAD_LEFT -> {
                                onSeekRelative(-10_000L)
                                true
                            }
                            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                onSeekRelative(10_000L)
                                true
                            }
                            KeyEvent.KEYCODE_DPAD_CENTER,
                            KeyEvent.KEYCODE_ENTER,
                            KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                onTogglePlayPause()
                                true
                            }
                            else -> false
                        }
                    }
                    .onSizeChanged { barWidthPx = it.width.coerceAtLeast(1) }
                    .pointerInput(durationMs) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            onSeekCommit((frac * durationMs).toLong())
                        }
                    }
                    .pointerInput(durationMs) {
                        var dragFraction = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                isScrubbing = true
                                dragFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                scrubMs = (dragFraction * durationMs).toLong()
                                onScrubStart()
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                dragFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                scrubMs = (dragFraction * durationMs).toLong()
                            },
                            onDragEnd = {
                                val target = scrubMs
                                isScrubbing = false
                                onSeekCommit(target)
                            },
                            onDragCancel = {
                                isScrubbing = false
                            }
                        )
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                // Background track
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (highlightBar) 7.dp else 4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (highlightBar) 0.38f else 0.25f))
                        .then(
                            if (isSeekActive) Modifier.border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                            else Modifier
                        )
                ) {
                    // Buffered fraction
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(bufferedFraction)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.45f))
                    )
                    // Played fraction
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progressFraction)
                            .clip(CircleShape)
                            .background(PrimeBlue)
                    )
                }

                // Thumb
                val thumbSize = if (highlightBar) 20.dp else 13.dp
                Box(
                    modifier = Modifier
                        .offset {
                            val thumbPx = if (highlightBar) 20f else 13f
                            val x = (barWidthPx * progressFraction - thumbPx).coerceIn(0f, (barWidthPx - thumbPx * 2).coerceAtLeast(0f))
                            IntOffset(x.roundToInt(), 0)
                        }
                        .size(thumbSize)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(2.5.dp, if (isSeekActive) Color.White else PrimeBlue, CircleShape)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatPlayerTime(displayedPosMs),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "/ ${formatPlayerTime(durationMs)}",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp
                    )
                }

                if (showNextEpisode) {
                    NextEpisodeButton(onPlayNext)
                }
            }
        }
    }
}

@Composable
private fun NextEpisodeButton(onPlayNext: () -> Unit) {
    AzPrimaryButton(
        onClick = onPlayNext,
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Icon(Icons.Default.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text("قسمت بعدی", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun PlayerSettingsPanel(
    initialTab: PlayerSettingsTab,
    isLive: Boolean,
    qualityOptions: List<VideoQualityOption>,
    isAutoQuality: Boolean,
    subtitleOptions: List<MediaTrackOption>,
    audioOptions: List<MediaTrackOption>,
    currentSpeed: Float,
    onSelectAutoQuality: () -> Unit,
    onSelectQuality: (VideoQualityOption) -> Unit,
    onSelectSubtitle: (MediaTrackOption?) -> Unit,
    onSelectAudio: (MediaTrackOption) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    val closeFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(40)
        runCatching { closeFocusRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 290.dp, max = 420.dp)
                .heightIn(max = 320.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(PrimeSurface.copy(alpha = 0.97f))
                .border(1.dp, BadgeOutline, RoundedCornerShape(20.dp))
                .clickable(enabled = false) {}
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SettingsTabChip("کیفیت", selectedTab == PlayerSettingsTab.QUALITY) {
                        selectedTab = PlayerSettingsTab.QUALITY
                    }
                    if (subtitleOptions.isNotEmpty()) {
                        SettingsTabChip("زیرنویس", selectedTab == PlayerSettingsTab.SUBTITLE) {
                            selectedTab = PlayerSettingsTab.SUBTITLE
                        }
                    }
                    if (audioOptions.size > 1) {
                        SettingsTabChip("صدا", selectedTab == PlayerSettingsTab.AUDIO) {
                            selectedTab = PlayerSettingsTab.AUDIO
                        }
                    }
                    if (!isLive) {
                        SettingsTabChip("سرعت", selectedTab == PlayerSettingsTab.SPEED) {
                            selectedTab = PlayerSettingsTab.SPEED
                        }
                    }
                }
                AzFocusableIconButton(
                    onClick = onDismiss,
                    icon = Icons.Default.Close,
                    contentDescription = "بستن",
                    size = 34.dp,
                    iconSize = 18.dp,
                    iconTint = TextSecondary,
                    containerColor = PrimeSurfaceHigh,
                    modifier = Modifier.focusRequester(closeFocusRequester)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when (selectedTab) {
                    PlayerSettingsTab.QUALITY -> {
                        SettingsOptionRow(
                            label = "خودکار (تنظیم هوشمند)",
                            selected = isAutoQuality,
                            onClick = {
                                onSelectAutoQuality()
                                onDismiss()
                            }
                        )
                        if (qualityOptions.isEmpty()) {
                            Text(
                                text = "این ویدیو فقط یک کیفیت دارد.",
                                color = TextTertiary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                            )
                        } else {
                            qualityOptions.forEach { option ->
                                SettingsOptionRow(
                                    label = option.label,
                                    selected = !isAutoQuality && option.isSelected,
                                    onClick = {
                                        onSelectQuality(option)
                                        onDismiss()
                                    }
                                )
                            }
                        }
                    }

                    PlayerSettingsTab.SUBTITLE -> {
                        val anySubSelected = subtitleOptions.any { it.isSelected }
                        SettingsOptionRow(
                            label = "خاموش",
                            selected = !anySubSelected,
                            onClick = {
                                onSelectSubtitle(null)
                                onDismiss()
                            }
                        )
                        subtitleOptions.forEach { option ->
                            SettingsOptionRow(
                                label = option.label,
                                selected = option.isSelected,
                                onClick = {
                                    onSelectSubtitle(option)
                                    onDismiss()
                                }
                            )
                        }
                    }

                    PlayerSettingsTab.AUDIO -> {
                        audioOptions.forEach { option ->
                            SettingsOptionRow(
                                label = option.label,
                                selected = option.isSelected,
                                onClick = {
                                    onSelectAudio(option)
                                    onDismiss()
                                }
                            )
                        }
                    }

                    PlayerSettingsTab.SPEED -> {
                        listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f).forEach { rate ->
                            SettingsOptionRow(
                                label = if (rate == 1.0f) "عادی (1.0x)" else "${rate}x",
                                selected = currentSpeed == rate,
                                onClick = {
                                    onSelectSpeed(rate)
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsTabChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val active by rememberAzActiveState(interactionSource)

    Box(
        modifier = Modifier
            .graphicsLayer(scaleX = if (active) 1.04f else 1f, scaleY = if (active) 1.04f else 1f)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) PrimeBlue else if (active) AzSurfaceElevated else PrimeSurfaceHigh)
            .border(
                width = if (active) 2.dp else 1.dp,
                color = if (active) Color.White else Color.Transparent,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(interactionSource = interactionSource, indication = ripple(), onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = if (selected || active) Color.White else TextSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected || active) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun SettingsOptionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val active by rememberAzActiveState(interactionSource)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    selected -> PrimeBlue.copy(alpha = 0.22f)
                    active -> AzSurfaceElevated
                    else -> PrimeSurfaceHigh.copy(alpha = 0.5f)
                }
            )
            .border(
                width = if (active) 2.dp else 1.dp,
                color = if (active) Color.White else if (selected) PrimeBlue else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(interactionSource = interactionSource, indication = ripple(), onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = if (selected || active) Color.White else TextSecondary,
            fontSize = 13.sp,
            fontWeight = if (selected || active) FontWeight.Bold else FontWeight.Normal
        )
        if (selected) {
            Icon(Icons.Default.Check, contentDescription = null, tint = PrimeBlue, modifier = Modifier.size(18.dp))
        }
    }
}

internal fun formatPlayerTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
}
