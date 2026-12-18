package ir.azanten.app.presentation.screens.player

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.azanten.app.data.local.LocalPlaybackEntry
import ir.azanten.app.data.remote.dto.AzLiveDto
import ir.azanten.app.data.remote.dto.AzVideoFileDto
import ir.azanten.app.data.repository.AzAntenRepository
import ir.azanten.app.util.AzImageResolver.bannerFor
import ir.azanten.app.util.AzImageResolver.posterFor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class AzPlayerTarget {
    data class Movie(val movieId: Long, val slug: String, val resumeSeconds: Long = 0L) : AzPlayerTarget()
    data class Episode(
        val seriesSlug: String,
        val seasonId: Long,
        val episodeId: Long,
        val resumeSeconds: Long = 0L
    ) : AzPlayerTarget()
    data class Live(val liveSlug: String) : AzPlayerTarget()
}

sealed class AzPlayerUiState {
    object Loading : AzPlayerUiState()
    object SubscriptionRequired : AzPlayerUiState()
    data class Error(val message: String) : AzPlayerUiState()
    data class LiveUpcoming(
        val live: AzLiveDto,
        val bannerUrl: String?
    ) : AzPlayerUiState()

    data class Ready(
        val title: String,
        val subtitle: String? = null,
        val streamUrl: String,
        val playbackFormat: String? = null,
        val isIframe: Boolean = false,
        val isLive: Boolean = false,
        val posterUrl: String? = null,
        val resumeSeconds: Long = 0L,
        val progressKey: String? = null,
        val mediaId: Long = 0L,
        val slug: String = "",
        val seriesId: Long? = null,
        val seriesSlug: String? = null,
        val seasonId: Long? = null,
        val nextEpisodeId: Long? = null
    ) : AzPlayerUiState()
}

@HiltViewModel
class AzPlayerViewModel @Inject constructor(
    private val repository: AzAntenRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<AzPlayerUiState>(AzPlayerUiState.Loading)
    val uiState: StateFlow<AzPlayerUiState> = _uiState.asStateFlow()

    private var currentTarget: AzPlayerTarget? = null
    private var livePollJob: Job? = null
    private var completionSent = false
    @Volatile
    private var latestStreamUrl: String? = null

    fun updateActiveStreamUrl(url: String) {
        if (url.isNotBlank()) {
            latestStreamUrl = url
        }
    }

    fun load(target: AzPlayerTarget) {
        currentTarget = target
        completionSent = false
        latestStreamUrl = null
        livePollJob?.cancel()

        viewModelScope.launch {
            _uiState.value = AzPlayerUiState.Loading
            when (target) {
                is AzPlayerTarget.Movie -> loadMovie(target)
                is AzPlayerTarget.Episode -> loadEpisode(target)
                is AzPlayerTarget.Live -> loadLive(target.liveSlug)
            }
        }
    }

    private suspend fun loadMovie(target: AzPlayerTarget.Movie) {
        try {
            coroutineScope {
                val subDef = async { repository.getMySubscription().getOrNull() }
                val movieDef = async { repository.getMovieBySlug(target.slug).getOrNull() }
                val filesDef = async { repository.getMovieVideoFiles(target.movieId).getOrNull().orEmpty() }
                val localDef = async { repository.getLocalProgress("movie:${target.movieId}") }

                val sub = subDef.await()
                if (sub != null && sub.subscriptionRequired && !sub.subscribed) {
                    movieDef.cancel()
                    filesDef.cancel()
                    localDef.cancel()
                    _uiState.value = AzPlayerUiState.SubscriptionRequired
                    return@coroutineScope
                }

                val movie = movieDef.await()
                val files = filesDef.await()
                val best = repository.pickBestVideoFile(files)
                if (best?.url.isNullOrBlank()) {
                    _uiState.value = AzPlayerUiState.Error("فایل ویدیویی قابل پخش برای این فیلم یافت نشد.")
                    return@coroutineScope
                }

                val tier = repository.deviceTier()
                val resume = target.resumeSeconds.takeIf { it > 0 }
                    ?: localDef.await()?.positionSeconds?.takeIf { it > 10 } ?: 0L

                latestStreamUrl = best!!.url!!
                _uiState.value = AzPlayerUiState.Ready(
                    title = movie?.title ?: target.slug,
                    subtitle = movie?.subTitle,
                    streamUrl = best.url!!,
                    playbackFormat = best.playbackFormat,
                    isIframe = best.urlType == "IFRAME",
                    isLive = false,
                    posterUrl = movie?.posterFor(tier),
                    resumeSeconds = resume,
                    progressKey = "movie:${target.movieId}",
                    mediaId = target.movieId,
                    slug = target.slug
                )
            }
        } catch (e: Exception) {
            _uiState.value = AzPlayerUiState.Error(e.message ?: "خطا در بارگذاری فیلم")
        }
    }

    private suspend fun loadEpisode(target: AzPlayerTarget.Episode) {
        try {
            coroutineScope {
                val subDef = async { repository.getMySubscription().getOrNull() }
                val seriesDef = async { repository.getSeriesBySlug(target.seriesSlug).getOrNull() }
                val epDef = async {
                    repository.getEpisodeDetail(target.seriesSlug, target.seasonId, target.episodeId).getOrNull()
                }
                val filesDef = async {
                    repository.getEpisodeVideoFiles(target.seriesSlug, target.seasonId, target.episodeId)
                        .getOrNull().orEmpty()
                }
                val localDef = async { repository.getLocalProgress("episode:${target.episodeId}") }

                val sub = subDef.await()
                if (sub != null && sub.subscriptionRequired && !sub.subscribed) {
                    seriesDef.cancel()
                    epDef.cancel()
                    filesDef.cancel()
                    localDef.cancel()
                    _uiState.value = AzPlayerUiState.SubscriptionRequired
                    return@coroutineScope
                }

                val series = seriesDef.await()
                val ep = epDef.await()
                val files = filesDef.await()
                val best = repository.pickBestVideoFile(files)
                if (best?.url.isNullOrBlank()) {
                    _uiState.value = AzPlayerUiState.Error("فایل ویدیویی قابل پخش برای این قسمت یافت نشد.")
                    return@coroutineScope
                }

                val season = series?.seasons?.firstOrNull { it.id == target.seasonId }
                val episodes = season?.episodes.orEmpty()
                val currentIdx = episodes.indexOfFirst { it.id == target.episodeId }
                val nextEp = if (currentIdx >= 0) {
                    episodes.drop(currentIdx + 1).firstOrNull { it.status != "COMING_SOON" }
                } else null

                val tier = repository.deviceTier()
                val resume = target.resumeSeconds.takeIf { it > 0 }
                    ?: localDef.await()?.positionSeconds?.takeIf { it > 10 } ?: 0L

                latestStreamUrl = best!!.url!!
                _uiState.value = AzPlayerUiState.Ready(
                    title = series?.title ?: target.seriesSlug,
                    subtitle = ep?.title ?: "قسمت",
                    streamUrl = best.url!!,
                    playbackFormat = best.playbackFormat,
                    isIframe = best.urlType == "IFRAME",
                    isLive = false,
                    posterUrl = series?.posterFor(tier),
                    resumeSeconds = resume,
                    progressKey = "episode:${target.episodeId}",
                    mediaId = target.episodeId,
                    slug = target.seriesSlug,
                    seriesId = series?.id,
                    seriesSlug = target.seriesSlug,
                    seasonId = target.seasonId,
                    nextEpisodeId = nextEp?.id
                )
            }
        } catch (e: Exception) {
            _uiState.value = AzPlayerUiState.Error(e.message ?: "خطا در بارگذاری قسمت")
        }
    }

    private suspend fun loadLive(slug: String) {
        try {
            val live = repository.getLiveBySlug(slug).getOrThrow()
            val tier = repository.deviceTier()
            val banner = live.bannerFor(tier)

            when (live.state?.uppercase()) {
                "UPCOMING" -> {
                    _uiState.value = AzPlayerUiState.LiveUpcoming(live = live, bannerUrl = banner)
                    scheduleLivePoll(slug)
                }
                "LIVE" -> {
                    val stream = when {
                        !live.iframeCode.isNullOrBlank() -> live.iframeCode to true
                        !live.hlsStreamUrl.isNullOrBlank() -> live.hlsStreamUrl to false
                        else -> null
                    }
                    if (stream == null) {
                        _uiState.value = AzPlayerUiState.Error("لینک پخش زنده در دسترس نیست.")
                    } else {
                        _uiState.value = AzPlayerUiState.Ready(
                            title = live.title,
                            subtitle = "پخش زنده",
                            streamUrl = stream.first,
                            playbackFormat = if (stream.second) null else "HLS",
                            isIframe = stream.second,
                            isLive = true,
                            posterUrl = banner,
                            slug = slug
                        )
                    }
                }
                else -> {
                    _uiState.value = AzPlayerUiState.Error("این پخش در حال حاضر فعال نیست یا به پایان رسیده است.")
                }
            }
        } catch (e: Exception) {
            _uiState.value = AzPlayerUiState.Error(e.message ?: "خطا در بارگذاری پخش زنده")
        }
    }

    private fun scheduleLivePoll(slug: String) {
        livePollJob?.cancel()
        livePollJob = viewModelScope.launch {
            while (true) {
                delay(5000)
                val live = repository.getLiveBySlug(slug).getOrNull() ?: continue
                if (live.state?.uppercase() != "UPCOMING") {
                    loadLive(slug)
                    break
                }
            }
        }
    }

    suspend fun refreshStreamUrl(): Pair<String, String?>? {
        val target = currentTarget ?: return null
        val files: List<AzVideoFileDto> = when (target) {
            is AzPlayerTarget.Movie -> repository.getMovieVideoFiles(target.movieId).getOrNull().orEmpty()
            is AzPlayerTarget.Episode -> repository.getEpisodeVideoFiles(
                target.seriesSlug, target.seasonId, target.episodeId
            ).getOrNull().orEmpty()
            is AzPlayerTarget.Live -> {
                val live = repository.getLiveBySlug(target.liveSlug).getOrNull()
                return live?.hlsStreamUrl?.let { it to "HLS" }
            }
        }
        val best = repository.pickBestVideoFile(files) ?: return null
        val url = best.url?.takeIf { it.isNotBlank() } ?: return null
        latestStreamUrl = url
        return url to best.playbackFormat
    }

    fun saveProgress(positionSec: Long, durationSec: Long) {
        val state = _uiState.value as? AzPlayerUiState.Ready ?: return
        val key = state.progressKey ?: return
        if (state.isLive || durationSec <= 0) return

        viewModelScope.launch {
            val kind = if (state.seriesSlug != null) "EPISODE" else "MOVIE"
            val titleDisplay = if (!state.subtitle.isNullOrBlank() && state.seriesSlug != null) {
                "${state.title} · ${state.subtitle}"
            } else {
                state.title
            }
            repository.saveLocalProgress(
                LocalPlaybackEntry(
                    key = key,
                    kind = kind,
                    mediaId = state.mediaId,
                    slug = state.slug,
                    title = titleDisplay,
                    posterUrl = state.posterUrl,
                    seriesSlug = state.seriesSlug,
                    seasonId = state.seasonId,
                    positionSeconds = positionSec,
                    durationSeconds = durationSec
                )
            )
        }
    }

    fun onPlaybackCompleted() {
        if (completionSent) return
        val state = _uiState.value as? AzPlayerUiState.Ready ?: return
        if (state.isLive || state.isIframe) return
        completionSent = true

        viewModelScope.launch {
            val streamUrl = latestStreamUrl ?: state.streamUrl
            val uri = runCatching { Uri.parse(streamUrl) }.getOrNull() ?: return@launch
            val token = uri.getQueryParameter("token") ?: return@launch
            if (state.seriesSlug == null) {
                repository.completeMovie(state.mediaId, token)
            } else {
                val seg = uri.pathSegments
                // api/v1/vod/series/{sid}/seasons/{season}/episodes/{eid}/entry
                val sid = seg.getOrNull(4)?.toLongOrNull() ?: state.seriesId
                val seasonId = seg.getOrNull(6)?.toLongOrNull() ?: state.seasonId
                val eid = seg.getOrNull(8)?.toLongOrNull() ?: state.mediaId
                if (sid != null && seasonId != null) {
                    repository.completeEpisode(sid, seasonId, eid, token)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        livePollJob?.cancel()
    }
}
