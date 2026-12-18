package ir.azanten.app.presentation.screens.player

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.provider.Settings
import android.view.KeyEvent
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.AdaptiveTrackSelection
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import ir.azanten.app.BuildConfig
import ir.azanten.app.presentation.components.*
import ir.azanten.app.presentation.theme.*
import ir.azanten.app.util.AzFormatters
import ir.azanten.app.util.DeviceCapabilities
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@UnstableApi
@Composable
fun AzPlayerScreen(
    target: AzPlayerTarget,
    onNavigateBack: () -> Unit,
    onSubscriptionRequired: () -> Unit,
    onPlayNextEpisode: ((seriesSlug: String, seasonId: Long, episodeId: Long) -> Unit)? = null,
    viewModel: AzPlayerViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }

    // Lock landscape on phone during video playback & enable immersive fullscreen; restore on exit
    DisposableEffect(activity) {
        val window = activity?.window
        val prev = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        val insetsController = window?.let { WindowCompat.getInsetsController(it, it.decorView) }

        if (window != null) {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            insetsController?.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insetsController?.hide(WindowInsetsCompat.Type.systemBars())
        }
        if (activity != null && !DeviceCapabilities.isTv(context)) {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }

        onDispose {
            if (window != null) {
                WindowCompat.setDecorFitsSystemWindows(window, true)
                insetsController?.show(WindowInsetsCompat.Type.systemBars())
                window.attributes = window.attributes.apply {
                    screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
            }
            activity?.requestedOrientation = prev
        }
    }

    LaunchedEffect(target) {
        viewModel.load(target)
    }

    val uiState by viewModel.uiState.collectAsState()

    BackHandler {
        onNavigateBack()
    }

    when (val state = uiState) {
        is AzPlayerUiState.Loading -> {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                AzLoadingState()
            }
        }

        is AzPlayerUiState.SubscriptionRequired -> {
            LaunchedEffect(Unit) {
                onSubscriptionRequired()
            }
            Box(Modifier.fillMaxSize().background(PrimeBg), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PrimeBlue)
            }
        }

        is AzPlayerUiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PrimeBg)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(PrimeSurface)
                        .border(1.dp, BadgeOutline, RoundedCornerShape(20.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = RatingGold, modifier = Modifier.size(36.dp))
                    Text("ویدیو در دسترس نیست", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(state.message, color = TextSecondary, fontSize = 13.sp, textAlign = TextAlign.Center)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AzPrimaryButton(onClick = { viewModel.load(target) }) {
                            Text("تلاش مجدد", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        AzSecondaryButton(onClick = onNavigateBack) {
                            Text("بازگشت", color = TextPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        is AzPlayerUiState.LiveUpcoming -> {
            LiveUpcomingOverlay(
                state = state,
                onBack = onNavigateBack
            )
        }

        is AzPlayerUiState.Ready -> {
            if (state.isIframe) {
                IframePlayerView(
                    htmlOrUrl = state.streamUrl,
                    title = state.title,
                    onBack = onNavigateBack
                )
            } else {
                ExoPlayerContent(
                    state = state,
                    onSaveProgress = { pos, dur -> viewModel.saveProgress(pos, dur) },
                    onRefreshStreamUrl = { viewModel.refreshStreamUrl() },
                    onCompleted = {
                        viewModel.onPlaybackCompleted()
                        val nextId = state.nextEpisodeId
                        if (nextId != null && state.seriesSlug != null && state.seasonId != null) {
                            onPlayNextEpisode?.invoke(state.seriesSlug, state.seasonId, nextId)
                        }
                    },
                    onPlayNext = {
                        val nextId = state.nextEpisodeId
                        if (nextId != null && state.seriesSlug != null && state.seasonId != null) {
                            onPlayNextEpisode?.invoke(state.seriesSlug, state.seasonId, nextId)
                        }
                    },
                    onBack = onNavigateBack
                )
            }
        }
    }
}

@Composable
private fun LiveUpcomingOverlay(
    state: AzPlayerUiState.LiveUpcoming,
    onBack: () -> Unit
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            nowMs = System.currentTimeMillis()
        }
    }
    val remainingSec = AzFormatters.formatCountdownMs(state.live.startTime, nowMs)

    Box(modifier = Modifier.fillMaxSize().background(PrimeBg)) {
        AsyncImage(
            model = state.bannerUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(modifier = Modifier.fillMaxSize().background(PrimeBg.copy(alpha = 0.72f)))

        AzFocusableIconButton(
            onClick = onBack,
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "بازگشت",
            size = 42.dp,
            shape = CircleShape,
            containerColor = PrimeSurface.copy(alpha = 0.85f),
            modifier = Modifier
                .statusBarsPadding()
                .padding(16.dp)
                .align(Alignment.TopStart)
        )

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 420.dp)
                .padding(20.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(PrimeSurface.copy(alpha = 0.95f))
                .border(1.dp, BadgeOutline, RoundedCornerShape(22.dp))
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (remainingSec > 0) "پخش به‌زودی آغاز می‌شود" else "در حال اتصال به پخش زنده...",
                color = TextSecondary,
                fontSize = 14.sp
            )
            Text(state.live.title, color = TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(
                text = AzFormatters.formatClock(remainingSec),
                color = PrimeBlue,
                fontSize = 40.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = if (remainingSec > 0)
                    "این صفحه با شروع رویداد به‌طور خودکار پخش را آغاز می‌کند."
                else "لطفاً چند لحظه صبر کنید.",
                color = TextTertiary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun IframePlayerView(
    htmlOrUrl: String,
    title: String,
    onBack: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    if (htmlOrUrl.trim().startsWith("<")) {
                        val html = "<html><body style='margin:0;background:#000;display:flex;align-items:center;justify-content:center;height:100vh;'>$htmlOrUrl</body></html>"
                        loadDataWithBaseURL("https://app.azanten.ir", html, "text/html", "utf-8", null)
                    } else {
                        loadUrl(htmlOrUrl)
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        AzFocusableIconButton(
            onClick = onBack,
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "بازگشت",
            size = 42.dp,
            shape = CircleShape,
            containerColor = Color.Black.copy(alpha = 0.65f),
            modifier = Modifier
                .statusBarsPadding()
                .padding(14.dp)
                .align(Alignment.TopStart)
        )
    }
}

private fun buildMediaItem(url: String, playbackFormat: String?, isLive: Boolean = false): MediaItem {
    val builder = MediaItem.Builder().setUri(url)
    val mimeType = when (playbackFormat?.uppercase()) {
        "HLS" -> MimeTypes.APPLICATION_M3U8
        "DASH" -> MimeTypes.APPLICATION_MPD
        "MP4" -> MimeTypes.VIDEO_MP4
        else -> {
            val lower = url.lowercase()
            when {
                lower.contains(".m3u8") || lower.contains("/api/v1/stream/entry") -> MimeTypes.APPLICATION_M3U8
                lower.contains(".mpd") -> MimeTypes.APPLICATION_MPD
                else -> null
            }
        }
    }
    if (mimeType != null) {
        builder.setMimeType(mimeType)
    }
    if (isLive) {
        builder.setLiveConfiguration(
            MediaItem.LiveConfiguration.Builder()
                .setTargetOffsetMs(6_000L)
                .setMinPlaybackSpeed(0.96f)
                .setMaxPlaybackSpeed(1.04f)
                .build()
        )
    }
    return builder.build()
}

@UnstableApi
@Composable
private fun ExoPlayerContent(
    state: AzPlayerUiState.Ready,
    onSaveProgress: (posSec: Long, durSec: Long) -> Unit,
    onRefreshStreamUrl: suspend () -> Pair<String, String?>?,
    onCompleted: () -> Unit,
    onPlayNext: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val isTv = remember(context) { DeviceCapabilities.isTv(context) }
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember(audioManager) { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    val scope = rememberCoroutineScope()
    val rootFocusRequester = remember { FocusRequester() }
    val playPauseFocusRequester = remember { FocusRequester() }

    var activeUrl by remember(state.streamUrl) { mutableStateOf(state.streamUrl) }
    var activeFormat by remember(state.streamUrl, state.playbackFormat) { mutableStateOf(state.playbackFormat) }
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var positionMs by remember { mutableLongStateOf(state.resumeSeconds * 1000L) }
    var bufferedMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var showControls by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var controlsEpoch by remember { mutableIntStateOf(0) }
    var speed by remember { mutableFloatStateOf(1.0f) }
    var resizeOption by remember { mutableStateOf(PlayerResizeOption.FIT) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var authRetryCount by remember { mutableIntStateOf(0) }

    var qualityOptions by remember { mutableStateOf<List<VideoQualityOption>>(emptyList()) }
    var isAutoQuality by remember { mutableStateOf(true) }
    var audioOptions by remember { mutableStateOf<List<MediaTrackOption>>(emptyList()) }
    var subtitleOptions by remember { mutableStateOf<List<MediaTrackOption>>(emptyList()) }
    var settingsTab by remember { mutableStateOf<PlayerSettingsTab?>(null) }

    var gestureHud by remember { mutableStateOf<GestureHudState?>(null) }
    var gestureHudEpoch by remember { mutableIntStateOf(0) }
    var showUnlockChip by remember { mutableStateOf(false) }

    BackHandler(enabled = settingsTab != null || isLocked || showControls) {
        when {
            settingsTab != null -> settingsTab = null
            isLocked -> showUnlockChip = true
            showControls -> showControls = false
        }
    }

    val trackSelector = remember(context) {
        val adaptiveFactory = AdaptiveTrackSelection.Factory(4_000, 10_000, 10_000, 0.75f)
        DefaultTrackSelector(context, adaptiveFactory).apply {
            parameters = buildUponParameters()
                .setViewportSizeToPhysicalDisplaySize(context, true)
                .setAllowVideoMixedMimeTypeAdaptiveness(true)
                .setAllowAudioMixedMimeTypeAdaptiveness(true)
                .build()
        }
    }

    val exoPlayer = remember(context, trackSelector, state.isLive) {
        val lowRam = DeviceCapabilities.isLowRam(context)
        val loadControl = if (state.isLive) {
            DefaultLoadControl.Builder()
                .setBufferDurationsMs(8_000, 20_000, 1_000, 2_500)
                .setTargetBufferBytes(if (lowRam) 32 * 1024 * 1024 else 64 * 1024 * 1024)
                .setBackBuffer(10_000, false)
                .build()
        } else {
            DefaultLoadControl.Builder()
                .setBufferDurationsMs(15_000, if (lowRam) 35_000 else 60_000, 1_250, 3_000)
                .setTargetBufferBytes(if (lowRam) 32 * 1024 * 1024 else 96 * 1024 * 1024)
                .setBackBuffer(if (lowRam) 10_000 else 20_000, false)
                .build()
        }

        val httpFactory = DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(15_000)
            .setAllowCrossProtocolRedirects(true)
            .setUserAgent("AzAnten-Android/${BuildConfig.VERSION_NAME}")

        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(context).setDataSourceFactory(httpFactory))
            .setTrackSelector(trackSelector)
            .setRenderersFactory(DefaultRenderersFactory(context).setEnableDecoderFallback(true))
            .setLoadControl(loadControl)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
    }

    LaunchedEffect(state.streamUrl, state.playbackFormat, state.isLive) {
        errorMsg = null
        activeUrl = state.streamUrl
        activeFormat = state.playbackFormat
        val item = buildMediaItem(state.streamUrl, state.playbackFormat, state.isLive)
        exoPlayer.setMediaItem(item)
        if (!state.isLive && state.resumeSeconds > 0L) {
            exoPlayer.seekTo(state.resumeSeconds * 1000L)
        }
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (!playing && !state.isLive) {
                    onSaveProgress(exoPlayer.currentPosition / 1000L, exoPlayer.duration / 1000L)
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                    authRetryCount = 0
                }
                if (playbackState == Player.STATE_ENDED && !state.isLive) {
                    onCompleted()
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                val hasVideoOverride = trackSelector.parameters.overrides.values.any { override ->
                    override.type == C.TRACK_TYPE_VIDEO
                }
                isAutoQuality = !hasVideoOverride
                qualityOptions = extractVideoQualities(tracks)
                audioOptions = extractMediaTracks(tracks, C.TRACK_TYPE_AUDIO, "صدا")
                subtitleOptions = extractMediaTracks(tracks, C.TRACK_TYPE_TEXT, "زیرنویس")
            }

            override fun onPlayerError(error: PlaybackException) {
                val cause = error.cause
                val isAuthCode = cause is HttpDataSource.InvalidResponseCodeException &&
                    (cause.responseCode == 401 || cause.responseCode == 403)
                if (isAuthCode && authRetryCount < 2) {
                    authRetryCount++
                    val resumeAtMs = exoPlayer.currentPosition
                    scope.launch {
                        val refreshed = onRefreshStreamUrl()
                        if (refreshed != null && refreshed.first.isNotBlank()) {
                            activeUrl = refreshed.first
                            activeFormat = refreshed.second ?: activeFormat
                            val freshItem = buildMediaItem(refreshed.first, activeFormat, state.isLive)
                            exoPlayer.setMediaItem(freshItem)
                            if (!state.isLive && resumeAtMs > 0) exoPlayer.seekTo(resumeAtMs)
                            exoPlayer.prepare()
                            exoPlayer.playWhenReady = true
                        } else {
                            errorMsg = "اعتبار لینک پخش به پایان رسید."
                        }
                    }
                } else {
                    errorMsg = "خطا در پخش ویدیو. اتصال اینترنت را بررسی کنید."
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            if (!state.isLive) {
                onSaveProgress(exoPlayer.currentPosition / 1000L, exoPlayer.duration / 1000L)
            }
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Progress + buffer ticker: avoid 400ms Compose recompositions while controls are hidden
    LaunchedEffect(exoPlayer, showControls, isPlaying, state.isLive) {
        if (showControls) {
            while (true) {
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                bufferedMs = exoPlayer.bufferedPosition.coerceAtLeast(0L)
                durationMs = exoPlayer.duration.coerceAtLeast(0L)
                delay(400)
            }
        } else if (isPlaying && !state.isLive) {
            while (true) {
                delay(15_000)
                onSaveProgress(exoPlayer.currentPosition / 1000L, exoPlayer.duration / 1000L)
            }
        }
    }

    // Auto-hide controls after 4s unless paused, locked, or settings open
    LaunchedEffect(showControls, isPlaying, isLocked, settingsTab, controlsEpoch) {
        if (showControls && isPlaying && !isLocked && settingsTab == null) {
            delay(4000)
            showControls = false
        }
    }

    // Auto-hide unlock chip
    LaunchedEffect(showUnlockChip) {
        if (showUnlockChip) {
            delay(2500)
            showUnlockChip = false
        }
    }

    // Auto-hide gesture HUD
    LaunchedEffect(gestureHudEpoch) {
        if (gestureHud != null) {
            delay(850)
            gestureHud = null
        }
    }

    // Keep root container focused whenever overlay is hidden or locked so remote keys always reach Compose
    LaunchedEffect(showControls, isLocked, settingsTab, errorMsg) {
        if ((!showControls || isLocked) && settingsTab == null && errorMsg == null) {
            delay(40)
            runCatching { rootFocusRequester.requestFocus() }
        }
    }

    fun seekRelative(deltaMs: Long) {
        if (state.isLive) return
        val maxDur = durationMs.coerceAtLeast(0L)
        val target = (exoPlayer.currentPosition + deltaMs).coerceIn(0L, if (maxDur > 0L) maxDur else Long.MAX_VALUE)
        exoPlayer.seekTo(target)
        positionMs = target
        gestureHud = GestureHudState(
            type = if (deltaMs >= 0) GestureHudType.SEEK_FORWARD else GestureHudType.SEEK_BACKWARD,
            seekLabel = if (deltaMs >= 0) "+${deltaMs / 1000} ثانیه" else "${deltaMs / 1000} ثانیه"
        )
        gestureHudEpoch++
        controlsEpoch++
    }

    val selectedQualityLabel = remember(qualityOptions, isAutoQuality) {
        if (isAutoQuality) "خودکار"
        else qualityOptions.firstOrNull { it.isSelected }?.label ?: "خودکار"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val code = keyEvent.nativeKeyEvent.keyCode

                if (isLocked) {
                    return@onPreviewKeyEvent when (code) {
                        KeyEvent.KEYCODE_DPAD_CENTER,
                        KeyEvent.KEYCODE_ENTER,
                        KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                            isLocked = false
                            showUnlockChip = false
                            showControls = true
                            controlsEpoch++
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_UP,
                        KeyEvent.KEYCODE_DPAD_DOWN,
                        KeyEvent.KEYCODE_DPAD_LEFT,
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            showUnlockChip = true
                            true
                        }
                        KeyEvent.KEYCODE_BACK -> {
                            showUnlockChip = true
                            true
                        }
                        else -> false
                    }
                }

                when (code) {
                    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_SPACE -> {
                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        showControls = true
                        controlsEpoch++
                        true
                    }
                    KeyEvent.KEYCODE_MEDIA_PLAY -> {
                        exoPlayer.play()
                        showControls = true
                        controlsEpoch++
                        true
                    }
                    KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                        exoPlayer.pause()
                        showControls = true
                        controlsEpoch++
                        true
                    }
                    KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                        seekRelative(10_000L)
                        true
                    }
                    KeyEvent.KEYCODE_MEDIA_REWIND -> {
                        seekRelative(-10_000L)
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_CENTER,
                    KeyEvent.KEYCODE_ENTER,
                    KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                        if (!showControls && settingsTab == null) {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            showControls = true
                            controlsEpoch++
                            true
                        } else {
                            controlsEpoch++
                            false
                        }
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        if (!showControls && settingsTab == null && !state.isLive) {
                            seekRelative(10_000L)
                            true
                        } else {
                            controlsEpoch++
                            false
                        }
                    }
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        if (!showControls && settingsTab == null && !state.isLive) {
                            seekRelative(-10_000L)
                            true
                        } else {
                            controlsEpoch++
                            false
                        }
                    }
                    KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN -> {
                        if (!showControls && settingsTab == null) {
                            showControls = true
                            controlsEpoch++
                            true
                        } else {
                            controlsEpoch++
                            false
                        }
                    }
                    KeyEvent.KEYCODE_BACK -> {
                        when {
                            settingsTab != null -> {
                                settingsTab = null
                                true
                            }
                            showControls -> {
                                showControls = false
                                true
                            }
                            else -> false
                        }
                    }
                    else -> false
                }
            }
            .then(
                if (!isTv) {
                    Modifier
                        .pointerInput(isLocked, state.isLive, durationMs) {
                            detectTapGestures(
                                onTap = {
                                    if (isLocked) {
                                        showUnlockChip = !showUnlockChip
                                    } else {
                                        showControls = !showControls
                                        if (showControls) controlsEpoch++
                                    }
                                },
                                onDoubleTap = { offset ->
                                    if (isLocked) return@detectTapGestures
                                    if (!state.isLive) {
                                        when {
                                            offset.x < size.width * 0.36f -> seekRelative(-10_000L)
                                            offset.x > size.width * 0.64f -> seekRelative(10_000L)
                                            else -> {
                                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                            }
                                        }
                                    } else {
                                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                    }
                                }
                            )
                        }
                        .pointerInput(isLocked) {
                            if (isLocked) return@pointerInput
                            var isBrightnessSide = true
                            var currentBrightness = 0.5f
                            var currentVolumeNorm = 0.5f
                            var lastSetVolume = -1

                            detectVerticalDragGestures(
                                onDragStart = { startOffset ->
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    isBrightnessSide = startOffset.x < w * 0.5f
                                    if (isBrightnessSide) {
                                        val winBrightness = activity?.window?.attributes?.screenBrightness ?: -1f
                                        currentBrightness = if (winBrightness in 0f..1f) {
                                            winBrightness
                                        } else {
                                            runCatching {
                                                Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS) / 255f
                                            }.getOrDefault(0.5f)
                                        }.coerceIn(0.02f, 1f)
                                    } else {
                                        val vol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                        currentVolumeNorm = (vol.toFloat() / maxVolume.toFloat()).coerceIn(0f, 1f)
                                        lastSetVolume = vol
                                    }
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    val rangePx = (size.height * 0.65f).coerceAtLeast(180f)
                                    val delta = -dragAmount / rangePx
                                    if (isBrightnessSide) {
                                        currentBrightness = (currentBrightness + delta).coerceIn(0.02f, 1f)
                                        activity?.window?.let { win ->
                                            win.attributes = win.attributes.apply {
                                                screenBrightness = currentBrightness
                                            }
                                        }
                                        gestureHud = GestureHudState(
                                            type = GestureHudType.BRIGHTNESS,
                                            valuePercent = (currentBrightness * 100f).roundToInt().coerceIn(2, 100)
                                        )
                                        gestureHudEpoch++
                                    } else {
                                        currentVolumeNorm = (currentVolumeNorm + delta).coerceIn(0f, 1f)
                                        val targetVol = (currentVolumeNorm * maxVolume).roundToInt().coerceIn(0, maxVolume)
                                        if (targetVol != lastSetVolume) {
                                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                                            lastSetVolume = targetVol
                                        }
                                        gestureHud = GestureHudState(
                                            type = GestureHudType.VOLUME,
                                            valuePercent = (currentVolumeNorm * 100f).roundToInt().coerceIn(0, 100)
                                        )
                                        gestureHudEpoch++
                                    }
                                }
                            )
                        }
                } else Modifier
            )
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    keepScreenOn = true
                    isFocusable = false
                    isFocusableInTouchMode = false
                    resizeMode = resizeOption.mode
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) view.player = exoPlayer
                if (view.resizeMode != resizeOption.mode) view.resizeMode = resizeOption.mode
            },
            modifier = Modifier.fillMaxSize()
        )

        if (isBuffering && errorMsg == null) {
            CircularProgressIndicator(
                color = PrimeBlue,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        if (errorMsg != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(16.dp))
                    .background(PrimeSurface.copy(alpha = 0.94f))
                    .border(1.dp, BadgeOutline, RoundedCornerShape(16.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(errorMsg!!, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                AzPrimaryButton(
                    onClick = {
                        errorMsg = null
                        exoPlayer.prepare()
                        exoPlayer.playWhenReady = true
                    }
                ) {
                    Text("تلاش مجدد", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Gesture HUD (brightness / volume / seek feedback)
        PlayerGestureHud(
            hud = gestureHud,
            modifier = Modifier.align(Alignment.Center).offset(y = (-84).dp)
        )

        // Screen-locked floating unlock chip
        AnimatedVisibility(
            visible = isLocked && showUnlockChip,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 18.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.Black.copy(alpha = 0.78f))
                    .border(1.dp, PrimeBlue, RoundedCornerShape(999.dp))
                    .clickable {
                        isLocked = false
                        showUnlockChip = false
                        showControls = true
                        controlsEpoch++
                    }
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Text("صفحه قفل است · برای باز کردن لمس کنید", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Main Player Controls Overlay
        AnimatedVisibility(
            visible = showControls && !isLocked && settingsTab == null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            LaunchedEffect(Unit) {
                delay(40)
                runCatching { playPauseFocusRequester.requestFocus() }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.75f),
                                Color.Black.copy(alpha = 0.12f),
                                Color.Black.copy(alpha = 0.86f)
                            )
                        )
                    )
            ) {
                Box(modifier = Modifier.align(Alignment.TopCenter)) {
                    PlayerTopBar(
                        title = state.title,
                        subtitle = state.subtitle,
                        isLive = state.isLive,
                        qualityLabel = selectedQualityLabel,
                        resizeOption = resizeOption,
                        speed = speed,
                        hasAudioOrSubtitle = subtitleOptions.isNotEmpty() || audioOptions.size > 1,
                        onBack = {
                            if (!state.isLive) {
                                onSaveProgress(exoPlayer.currentPosition / 1000L, exoPlayer.duration / 1000L)
                            }
                            onBack()
                        },
                        onCycleResize = {
                            val values = PlayerResizeOption.entries
                            resizeOption = values[(values.indexOf(resizeOption) + 1) % values.size]
                            controlsEpoch++
                        },
                        onToggleLock = {
                            isLocked = true
                            showControls = false
                            showUnlockChip = true
                        },
                        onOpenSettings = { tab ->
                            settingsTab = tab
                        }
                    )
                }

                // Center Play / Seek Controls (always LTR: -10s left, +10s right)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(30.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!state.isLive) {
                            AzFocusableIconButton(
                                onClick = { seekRelative(-10_000L) },
                                icon = Icons.Default.Replay10,
                                contentDescription = "-10s",
                                size = 54.dp,
                                iconSize = 30.dp,
                                shape = CircleShape,
                                containerColor = Color.Black.copy(alpha = 0.55f)
                            )
                        }

                        AzFocusableIconButton(
                            onClick = {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                controlsEpoch++
                            },
                            icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "توقف" else "پخش",
                            size = 68.dp,
                            iconSize = 38.dp,
                            shape = CircleShape,
                            containerColor = PrimeBlue,
                            focusedContainerColor = Color(0xFFE21B1B),
                            modifier = Modifier.focusRequester(playPauseFocusRequester)
                        )

                        if (!state.isLive) {
                            AzFocusableIconButton(
                                onClick = { seekRelative(10_000L) },
                                icon = Icons.Default.Forward10,
                                contentDescription = "+10s",
                                size = 54.dp,
                                iconSize = 30.dp,
                                shape = CircleShape,
                                containerColor = Color.Black.copy(alpha = 0.55f)
                            )
                        }
                    }
                }

                SmoothPlayerSeekBar(
                    positionMs = positionMs,
                    bufferedMs = bufferedMs,
                    durationMs = durationMs,
                    isLive = state.isLive,
                    showNextEpisode = !state.isLive && state.nextEpisodeId != null,
                    onScrubStart = { controlsEpoch++ },
                    onSeekCommit = { targetMs ->
                        exoPlayer.seekTo(targetMs)
                        positionMs = targetMs
                        controlsEpoch++
                    },
                    onSeekRelative = { delta -> seekRelative(delta) },
                    onTogglePlayPause = {
                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        controlsEpoch++
                    },
                    onPlayNext = onPlayNext,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }

        // Settings Panel (Quality / Subtitles / Audio / Speed)
        if (settingsTab != null) {
            PlayerSettingsPanel(
                initialTab = settingsTab!!,
                isLive = state.isLive,
                qualityOptions = qualityOptions,
                isAutoQuality = isAutoQuality,
                subtitleOptions = subtitleOptions,
                audioOptions = audioOptions,
                currentSpeed = speed,
                onSelectAutoQuality = {
                    trackSelector.parameters = trackSelector.parameters.buildUpon()
                        .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                        .build()
                    isAutoQuality = true
                    controlsEpoch++
                },
                onSelectQuality = { option ->
                    val group = option.trackGroup ?: return@PlayerSettingsPanel
                    trackSelector.parameters = trackSelector.parameters.buildUpon()
                        .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                        .addOverride(TrackSelectionOverride(group, option.trackIndices))
                        .build()
                    isAutoQuality = false
                    controlsEpoch++
                },
                onSelectSubtitle = { option ->
                    if (option == null || option.trackGroup == null) {
                        trackSelector.parameters = trackSelector.parameters.buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                            .build()
                    } else {
                        trackSelector.parameters = trackSelector.parameters.buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                            .addOverride(TrackSelectionOverride(option.trackGroup, listOf(option.trackIndex)))
                            .build()
                    }
                    controlsEpoch++
                },
                onSelectAudio = { option ->
                    val group = option.trackGroup ?: return@PlayerSettingsPanel
                    trackSelector.parameters = trackSelector.parameters.buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                        .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                        .addOverride(TrackSelectionOverride(group, listOf(option.trackIndex)))
                        .build()
                    controlsEpoch++
                },
                onSelectSpeed = { rate ->
                    speed = rate
                    exoPlayer.setPlaybackSpeed(rate)
                    controlsEpoch++
                },
                onDismiss = {
                    settingsTab = null
                    controlsEpoch++
                }
            )
        }
    }
}

private fun extractVideoQualities(tracks: Tracks): List<VideoQualityOption> {
    val byHeight = linkedMapOf<Int, MutableList<Pair<androidx.media3.common.TrackGroup, Int>>>()
    val selectedHeights = mutableSetOf<Int>()

    for (group in tracks.groups) {
        if (group.type != C.TRACK_TYPE_VIDEO) continue
        for (i in 0 until group.length) {
            if (!group.isTrackSupported(i)) continue
            val format = group.getTrackFormat(i)
            val height = format.height
            if (height <= 0) continue
            byHeight.getOrPut(height) { mutableListOf() }.add(group.mediaTrackGroup to i)
            if (group.isTrackSelected(i)) selectedHeights.add(height)
        }
    }

    return byHeight.entries
        .sortedByDescending { it.key }
        .mapNotNull { (height, refs) ->
            val firstGroup = refs.firstOrNull()?.first ?: return@mapNotNull null
            val sameGroupIndices = refs.filter { it.first == firstGroup }.map { it.second }
            VideoQualityOption(
                label = "${height}p",
                height = height,
                trackGroup = firstGroup,
                trackIndices = sameGroupIndices,
                isSelected = height in selectedHeights
            )
        }
}

private fun extractMediaTracks(tracks: Tracks, trackType: Int, fallbackPrefix: String): List<MediaTrackOption> {
    val list = mutableListOf<MediaTrackOption>()
    var counter = 1
    for (group in tracks.groups) {
        if (group.type != trackType) continue
        for (i in 0 until group.length) {
            if (!group.isTrackSupported(i)) continue
            val format = group.getTrackFormat(i)
            val label = formatTrackLabel(format.label, format.language, "$fallbackPrefix $counter")
            counter++
            list.add(
                MediaTrackOption(
                    label = label,
                    trackGroup = group.mediaTrackGroup,
                    trackIndex = i,
                    isSelected = group.isTrackSelected(i)
                )
            )
        }
    }
    return list
}

private fun formatTrackLabel(label: String?, language: String?, fallback: String): String {
    if (!label.isNullOrBlank()) return label
    if (!language.isNullOrBlank() && language != "und") {
        return runCatching {
            val loc = Locale.forLanguageTag(language)
            loc.getDisplayLanguage(Locale.forLanguageTag("fa")).takeIf { it.isNotBlank() && it != language }
                ?: loc.displayLanguage.takeIf { it.isNotBlank() }
                ?: language.uppercase()
        }.getOrDefault(language.uppercase())
    }
    return fallback
}
