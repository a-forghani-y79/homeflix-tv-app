package ir.azanten.app.presentation.screens.browse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.azanten.app.data.remote.dto.*
import ir.azanten.app.data.repository.AzAntenRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class BrowseTypeFilter(val label: String) {
    ALL("همه"),
    MOVIE("فیلم"),
    SERIES("سریال"),
    LIVE("پخش زنده")
}

enum class BrowseSortOption(val label: String, val sortField: String, val direction: String) {
    NEWEST("جدیدترین", "id", "DESC"),
    MOST_VIEWED("پربازدیدترین", "viewCount", "DESC"),
    TOP_RATED("بالاترین امتیاز", "imdbRating", "DESC")
}

data class AzBrowseUiState(
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val error: String? = null,
    val items: List<AzMediaCardItem> = emptyList(),
    val totalCount: Long = 0L,
    val currentPage: Int = 0,
    val hasMore: Boolean = false,
    val selectedType: BrowseTypeFilter = BrowseTypeFilter.ALL,
    val selectedGenre: AzGenreDto? = null,
    val selectedLanguage: AzLanguageDto? = null,
    val selectedCategoryId: Long? = null,
    val selectedSort: BrowseSortOption = BrowseSortOption.NEWEST,
    val searchQuery: String = "",
    val genres: List<AzGenreDto> = emptyList(),
    val languages: List<AzLanguageDto> = emptyList()
)

@HiltViewModel
class AzBrowseViewModel @Inject constructor(
    private val repository: AzAntenRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AzBrowseUiState())
    val uiState: StateFlow<AzBrowseUiState> = _uiState.asStateFlow()

    private var initializedForKey: String? = null

    fun initialize(initialType: String?, initialCategoryId: Long?, initialSearch: String?) {
        val key = "${initialType.orEmpty()}|${initialCategoryId ?: -1}|${initialSearch.orEmpty()}"
        if (initializedForKey == key) return
        initializedForKey = key

        val typeFilter = when (initialType?.uppercase()) {
            "MOVIE" -> BrowseTypeFilter.MOVIE
            "SERIES" -> BrowseTypeFilter.SERIES
            "LIVE" -> BrowseTypeFilter.LIVE
            else -> BrowseTypeFilter.ALL
        }

        _uiState.value = _uiState.value.copy(
            selectedType = typeFilter,
            selectedCategoryId = initialCategoryId?.takeIf { it > 0 },
            searchQuery = initialSearch.orEmpty()
        )

        viewModelScope.launch {
            coroutineScope {
                val genresDef = async { repository.getGenres().getOrNull().orEmpty() }
                val langsDef = async { repository.getLanguages().getOrNull().orEmpty() }
                _uiState.value = _uiState.value.copy(
                    genres = genresDef.await(),
                    languages = langsDef.await()
                )
            }
        }
        fetchPage(page = 0, append = false)
    }

    fun setType(type: BrowseTypeFilter) {
        if (_uiState.value.selectedType == type) return
        _uiState.value = _uiState.value.copy(selectedType = type, selectedCategoryId = null)
        fetchPage(page = 0, append = false)
    }

    fun setGenre(genre: AzGenreDto?) {
        _uiState.value = _uiState.value.copy(selectedGenre = genre)
        fetchPage(page = 0, append = false)
    }

    fun setLanguage(language: AzLanguageDto?) {
        _uiState.value = _uiState.value.copy(selectedLanguage = language)
        fetchPage(page = 0, append = false)
    }

    fun setSort(sort: BrowseSortOption) {
        _uiState.value = _uiState.value.copy(selectedSort = sort)
        fetchPage(page = 0, append = false)
    }

    fun updateSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun applySearch() {
        fetchPage(page = 0, append = false)
    }

    fun resetFilters() {
        _uiState.value = _uiState.value.copy(
            selectedType = BrowseTypeFilter.ALL,
            selectedGenre = null,
            selectedLanguage = null,
            selectedCategoryId = null,
            selectedSort = BrowseSortOption.NEWEST,
            searchQuery = ""
        )
        fetchPage(page = 0, append = false)
    }

    fun loadMore() {
        val state = _uiState.value
        if (state.isLoading || state.isLoadingMore || !state.hasMore) return
        fetchPage(page = state.currentPage + 1, append = true)
    }

    fun retry() {
        fetchPage(page = 0, append = false)
    }

    private fun fetchPage(page: Int, append: Boolean) {
        viewModelScope.launch {
            _uiState.value = if (append) {
                _uiState.value.copy(isLoadingMore = true, error = null)
            } else {
                _uiState.value.copy(isLoading = true, error = null)
            }

            val s = _uiState.value
            val tier = repository.deviceTier()
            val query = s.searchQuery.trim().takeIf { it.isNotEmpty() }
            val genreId = s.selectedGenre?.id
            val langId = s.selectedLanguage?.id
            val catId = s.selectedCategoryId
            val sortField = s.selectedSort.sortField
            val dir = s.selectedSort.direction

            try {
                when (s.selectedType) {
                    BrowseTypeFilter.MOVIE -> {
                        val res = repository.getMovies(page, 20, sortField, dir, query, genreId, langId, catId)
                        val body = res.getOrThrow()
                        val mapped = body.content.map { with(repository) { it.toCardItem(tier) } }
                        val combined = if (append) s.items + mapped else mapped
                        val totalPages = body.page?.totalPages ?: 1
                        val totalElements = body.page?.totalElements ?: combined.size.toLong()
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            isLoadingMore = false,
                            items = combined,
                            totalCount = totalElements,
                            currentPage = page,
                            hasMore = page + 1 < totalPages
                        )
                    }

                    BrowseTypeFilter.SERIES -> {
                        val res = repository.getSeries(page, 20, sortField, dir, query, genreId, langId, catId)
                        val body = res.getOrThrow()
                        val mapped = body.content.map { with(repository) { it.toCardItem(tier) } }
                        val combined = if (append) s.items + mapped else mapped
                        val totalPages = body.page?.totalPages ?: 1
                        val totalElements = body.page?.totalElements ?: combined.size.toLong()
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            isLoadingMore = false,
                            items = combined,
                            totalCount = totalElements,
                            currentPage = page,
                            hasMore = page + 1 < totalPages
                        )
                    }

                    BrowseTypeFilter.LIVE -> {
                        val res = repository.getLives(page, 20, "id", "DESC", query)
                        val body = res.getOrThrow()
                        val mapped = body.content.map { with(repository) { it.toCardItem(tier) } }
                        val combined = if (append) s.items + mapped else mapped
                        val totalPages = body.page?.totalPages ?: 1
                        val totalElements = body.page?.totalElements ?: combined.size.toLong()
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            isLoadingMore = false,
                            items = combined,
                            totalCount = totalElements,
                            currentPage = page,
                            hasMore = page + 1 < totalPages
                        )
                    }

                    BrowseTypeFilter.ALL -> {
                        coroutineScope {
                            val mDef = async {
                                repository.getMovies(page, 12, sortField, dir, query, genreId, langId, catId).getOrNull()
                            }
                            val sDef = async {
                                repository.getSeries(page, 12, sortField, dir, query, genreId, langId, catId).getOrNull()
                            }
                            val mBody = mDef.await()
                            val sBody = sDef.await()
                            val movies = mBody?.content.orEmpty().map { with(repository) { it.toCardItem(tier) } }
                            val series = sBody?.content.orEmpty().map { with(repository) { it.toCardItem(tier) } }
                            val combined = if (append) s.items + movies + series else movies + series
                            val mTotal = mBody?.page?.totalElements ?: movies.size.toLong()
                            val sTotal = sBody?.page?.totalElements ?: series.size.toLong()
                            val maxPages = maxOf(mBody?.page?.totalPages ?: 1, sBody?.page?.totalPages ?: 1)
                            _uiState.value = _uiState.value.copy(
                                isLoading = false,
                                isLoadingMore = false,
                                items = combined,
                                totalCount = mTotal + sTotal,
                                currentPage = page,
                                hasMore = page + 1 < maxPages
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isLoadingMore = false,
                    error = e.message ?: "خطا در بارگذاری کاتالوگ"
                )
            }
        }
    }
}
