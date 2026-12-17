package ir.azanten.app.presentation.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.azanten.app.data.remote.dto.AzMediaCardItem
import ir.azanten.app.data.repository.AzAntenRepository
import ir.azanten.app.presentation.screens.browse.BrowseTypeFilter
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

data class AzSearchUiState(
    val query: String = "",
    val activeTab: BrowseTypeFilter = BrowseTypeFilter.ALL,
    val isLoading: Boolean = false,
    val movieResults: List<AzMediaCardItem> = emptyList(),
    val seriesResults: List<AzMediaCardItem> = emptyList(),
    val liveResults: List<AzMediaCardItem> = emptyList(),
    val featuredSuggestions: List<AzMediaCardItem> = emptyList(),
    val error: String? = null
) {
    val allResults: List<AzMediaCardItem> get() = movieResults + seriesResults + liveResults
    val filteredResults: List<AzMediaCardItem>
        get() = when (activeTab) {
            BrowseTypeFilter.ALL -> allResults
            BrowseTypeFilter.MOVIE -> movieResults
            BrowseTypeFilter.SERIES -> seriesResults
            BrowseTypeFilter.LIVE -> liveResults
        }
}

@HiltViewModel
class AzSearchViewModel @Inject constructor(
    private val repository: AzAntenRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AzSearchUiState())
    val uiState: StateFlow<AzSearchUiState> = _uiState.asStateFlow()

    val popularTags = listOf(
        "انیمیشن", "اکشن", "کمدی", "درام", "علمی تخیلی", "سریال ایرانی", "ترکی", "فیلم جدید"
    )

    private var searchJob: Job? = null

    init {
        loadFeaturedSuggestions()
    }

    private fun loadFeaturedSuggestions() {
        viewModelScope.launch {
            val tier = repository.deviceTier()
            val movies = repository.getMovies(page = 0, size = 6, sort = "viewCount", direction = "DESC")
                .getOrNull()?.content.orEmpty()
                .map { with(repository) { it.toCardItem(tier) } }
            _uiState.value = _uiState.value.copy(featuredSuggestions = movies)
        }
    }

    fun setTab(tab: BrowseTypeFilter) {
        _uiState.value = _uiState.value.copy(activeTab = tab)
    }

    fun onQueryChanged(newQuery: String) {
        _uiState.value = _uiState.value.copy(query = newQuery, error = null)
        searchJob?.cancel()
        if (newQuery.isBlank()) {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                movieResults = emptyList(),
                seriesResults = emptyList(),
                liveResults = emptyList()
            )
            return
        }
        searchJob = viewModelScope.launch {
            delay(280)
            executeSearch(newQuery.trim())
        }
    }

    fun applyTag(tag: String) {
        _uiState.value = _uiState.value.copy(query = tag, error = null)
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            executeSearch(tag)
        }
    }

    private suspend fun executeSearch(term: String) {
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        val tier = repository.deviceTier()
        try {
            coroutineScope {
                val mDef = async { repository.getMovies(page = 0, size = 12, search = term).getOrNull()?.content.orEmpty() }
                val sDef = async { repository.getSeries(page = 0, size = 12, search = term).getOrNull()?.content.orEmpty() }
                val lDef = async { repository.getLives(page = 0, size = 6, search = term).getOrNull()?.content.orEmpty() }

                val movies = mDef.await().map { with(repository) { it.toCardItem(tier) } }
                val series = sDef.await().map { with(repository) { it.toCardItem(tier) } }
                val lives = lDef.await().map { with(repository) { it.toCardItem(tier) } }

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    movieResults = movies,
                    seriesResults = series,
                    liveResults = lives
                )
            }
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                error = e.message ?: "خطا در جستجو"
            )
        }
    }
}
