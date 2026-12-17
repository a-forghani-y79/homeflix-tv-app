package ir.azanten.app.presentation.screens.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.azanten.app.data.local.LocalPlaybackEntry
import ir.azanten.app.data.remote.dto.AzLiveDto
import ir.azanten.app.data.remote.dto.AzMovieDto
import ir.azanten.app.data.remote.dto.AzSeriesDto
import ir.azanten.app.data.repository.AzAntenRepository
import ir.azanten.app.util.AzImageResolver
import ir.azanten.app.util.AzImageResolver.bannerFor
import ir.azanten.app.util.AzImageResolver.posterFor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

// ─── Movie Detail ViewModel ────────────────────────────────────────────────────

sealed class AzMovieDetailUiState {
    object Loading : AzMovieDetailUiState()
    data class Error(val message: String) : AzMovieDetailUiState()
    data class Success(
        val movie: AzMovieDto,
        val bannerUrl: String?,
        val posterUrl: String?,
        val isSaved: Boolean,
        val referralCode: String?,
        val savedProgress: LocalPlaybackEntry?
    ) : AzMovieDetailUiState()
}

@HiltViewModel
class AzMovieDetailViewModel @Inject constructor(
    private val repository: AzAntenRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<AzMovieDetailUiState>(AzMovieDetailUiState.Loading)
    val uiState: StateFlow<AzMovieDetailUiState> = _uiState.asStateFlow()

    private val _saveLoading = MutableStateFlow(false)
    val saveLoading: StateFlow<Boolean> = _saveLoading.asStateFlow()

    fun load(slug: String) {
        viewModelScope.launch {
            _uiState.value = AzMovieDetailUiState.Loading
            val tier = repository.deviceTier()
            try {
                coroutineScope {
                    val movieDef = async { repository.getMovieBySlug(slug) }
                    val savedDef = async { repository.getSavedMovies().getOrNull().orEmpty() }
                    val refDef = async { repository.getMyReferral().getOrNull()?.referralCode }

                    val movie = movieDef.await().getOrThrow()
                    val isSaved = savedDef.await().any { it.id == movie.id || it.slug == movie.slug }
                    val progress = repository.getLocalProgress("movie:${movie.id}")

                    _uiState.value = AzMovieDetailUiState.Success(
                        movie = movie,
                        bannerUrl = movie.bannerFor(tier),
                        posterUrl = movie.posterFor(tier),
                        isSaved = isSaved,
                        referralCode = refDef.await(),
                        savedProgress = progress
                    )
                }
            } catch (e: Exception) {
                _uiState.value = AzMovieDetailUiState.Error(e.message ?: "خطا در بارگذاری اطلاعات فیلم")
            }
        }
    }

    fun toggleSave() {
        val current = _uiState.value as? AzMovieDetailUiState.Success ?: return
        if (_saveLoading.value) return
        viewModelScope.launch {
            _saveLoading.value = true
            val res = if (current.isSaved) {
                repository.removeSavedMovie(current.movie.id)
            } else {
                repository.saveMovie(current.movie.id)
            }
            if (res.isSuccess) {
                _uiState.value = current.copy(isSaved = !current.isSaved)
            }
            _saveLoading.value = false
        }
    }
}

// ─── Series Detail ViewModel ───────────────────────────────────────────────────

sealed class AzSeriesDetailUiState {
    object Loading : AzSeriesDetailUiState()
    data class Error(val message: String) : AzSeriesDetailUiState()
    data class Success(
        val series: AzSeriesDto,
        val bannerUrl: String?,
        val posterUrl: String?,
        val isSaved: Boolean,
        val referralCode: String?,
        val selectedSeasonIndex: Int = 0
    ) : AzSeriesDetailUiState()
}

@HiltViewModel
class AzSeriesDetailViewModel @Inject constructor(
    private val repository: AzAntenRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<AzSeriesDetailUiState>(AzSeriesDetailUiState.Loading)
    val uiState: StateFlow<AzSeriesDetailUiState> = _uiState.asStateFlow()

    private val _saveLoading = MutableStateFlow(false)
    val saveLoading: StateFlow<Boolean> = _saveLoading.asStateFlow()

    fun load(slug: String) {
        viewModelScope.launch {
            _uiState.value = AzSeriesDetailUiState.Loading
            val tier = repository.deviceTier()
            try {
                coroutineScope {
                    val seriesDef = async { repository.getSeriesBySlug(slug) }
                    val savedDef = async { repository.getSavedSeries().getOrNull().orEmpty() }
                    val refDef = async { repository.getMyReferral().getOrNull()?.referralCode }

                    val series = seriesDef.await().getOrThrow()
                    val isSaved = savedDef.await().any { it.id == series.id || it.slug == series.slug }

                    _uiState.value = AzSeriesDetailUiState.Success(
                        series = series,
                        bannerUrl = series.bannerFor(tier),
                        posterUrl = series.posterFor(tier),
                        isSaved = isSaved,
                        referralCode = refDef.await(),
                        selectedSeasonIndex = 0
                    )
                }
            } catch (e: Exception) {
                _uiState.value = AzSeriesDetailUiState.Error(e.message ?: "خطا در بارگذاری اطلاعات سریال")
            }
        }
    }

    fun selectSeason(index: Int) {
        val current = _uiState.value as? AzSeriesDetailUiState.Success ?: return
        if (index in current.series.seasons.indices) {
            _uiState.value = current.copy(selectedSeasonIndex = index)
        }
    }

    fun toggleSave() {
        val current = _uiState.value as? AzSeriesDetailUiState.Success ?: return
        if (_saveLoading.value) return
        viewModelScope.launch {
            _saveLoading.value = true
            val res = if (current.isSaved) {
                repository.removeSavedSeries(current.series.id)
            } else {
                repository.saveSeries(current.series.id)
            }
            if (res.isSuccess) {
                _uiState.value = current.copy(isSaved = !current.isSaved)
            }
            _saveLoading.value = false
        }
    }
}

// ─── Live Detail ViewModel ─────────────────────────────────────────────────────

sealed class AzLiveDetailUiState {
    object Loading : AzLiveDetailUiState()
    data class Error(val message: String) : AzLiveDetailUiState()
    data class Success(
        val live: AzLiveDto,
        val bannerUrl: String?,
        val posterUrl: String?,
        val isSaved: Boolean
    ) : AzLiveDetailUiState()
}

@HiltViewModel
class AzLiveDetailViewModel @Inject constructor(
    private val repository: AzAntenRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<AzLiveDetailUiState>(AzLiveDetailUiState.Loading)
    val uiState: StateFlow<AzLiveDetailUiState> = _uiState.asStateFlow()

    fun load(slug: String) {
        viewModelScope.launch {
            _uiState.value = AzLiveDetailUiState.Loading
            val tier = repository.deviceTier()
            try {
                val live = repository.getLiveBySlug(slug).getOrThrow()
                val savedSlugs = repository.getSavedLiveSlugs()
                _uiState.value = AzLiveDetailUiState.Success(
                    live = live,
                    bannerUrl = live.bannerFor(tier),
                    posterUrl = live.posterFor(tier),
                    isSaved = savedSlugs.contains(live.slug)
                )
            } catch (e: Exception) {
                _uiState.value = AzLiveDetailUiState.Error(e.message ?: "خطا در بارگذاری پخش زنده")
            }
        }
    }

    fun toggleSave() {
        val current = _uiState.value as? AzLiveDetailUiState.Success ?: return
        viewModelScope.launch {
            val added = repository.toggleSavedLive(current.live.slug)
            _uiState.value = current.copy(isSaved = added)
        }
    }
}
