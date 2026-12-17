package ir.azanten.app.presentation.screens.mylist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.azanten.app.data.remote.dto.AzMediaCardItem
import ir.azanten.app.data.remote.dto.AzMediaKind
import ir.azanten.app.data.repository.AzAntenRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class MyListUiState {
    object Loading : MyListUiState()
    data class Error(val message: String) : MyListUiState()
    data class Success(val items: List<AzMediaCardItem>) : MyListUiState()
}

@HiltViewModel
class MyListViewModel @Inject constructor(
    private val repository: AzAntenRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<MyListUiState>(MyListUiState.Loading)
    val uiState: StateFlow<MyListUiState> = _uiState.asStateFlow()

    init {
        loadMyList()
    }

    fun loadMyList() {
        viewModelScope.launch {
            _uiState.value = MyListUiState.Loading
            val tier = repository.deviceTier()
            try {
                coroutineScope {
                    val moviesDef = async { repository.getSavedMovies().getOrNull().orEmpty() }
                    val seriesDef = async { repository.getSavedSeries().getOrNull().orEmpty() }
                    val liveSlugsDef = async { repository.getSavedLiveSlugs() }
                    val allLivesDef = async { repository.getLives(0, 50).getOrNull()?.content.orEmpty() }

                    val movies = moviesDef.await().map { with(repository) { it.toCardItem(tier) } }
                    val series = seriesDef.await().map { with(repository) { it.toCardItem(tier) } }
                    val savedSlugs = liveSlugsDef.await()
                    val lives = allLivesDef.await()
                        .filter { it.slug in savedSlugs }
                        .map { with(repository) { it.toCardItem(tier) } }

                    _uiState.value = MyListUiState.Success(movies + series + lives)
                }
            } catch (e: Exception) {
                _uiState.value = MyListUiState.Error(e.message ?: "خطا در دریافت لیست تماشا")
            }
        }
    }

    fun removeItem(item: AzMediaCardItem) {
        viewModelScope.launch {
            when (item.mediaKind) {
                AzMediaKind.MOVIE -> repository.removeSavedMovie(item.id)
                AzMediaKind.SERIES -> repository.removeSavedSeries(item.id)
                AzMediaKind.LIVE -> repository.toggleSavedLive(item.slug)
            }
            val current = _uiState.value as? MyListUiState.Success ?: return@launch
            _uiState.value = MyListUiState.Success(
                current.items.filterNot { it.mediaKind == item.mediaKind && it.id == item.id && it.slug == item.slug }
            )
        }
    }
}
