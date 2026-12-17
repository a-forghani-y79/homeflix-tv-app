package ir.azanten.app.presentation.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.azanten.app.data.local.LocalPlaybackEntry
import ir.azanten.app.data.remote.dto.*
import ir.azanten.app.data.repository.AzAntenRepository
import ir.azanten.app.util.AzImageResolver
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CategoryRailUi(
    val id: Long,
    val name: String,
    val items: List<AzMediaCardItem>
)

sealed class AzHomeUiState {
    object Loading : AzHomeUiState()
    data class Error(val message: String) : AzHomeUiState()
    data class Success(
        val slides: List<AzSlideDto> = emptyList(),
        val continueWatching: List<LocalPlaybackEntry> = emptyList(),
        val liveItems: List<AzMediaCardItem> = emptyList(),
        val latestMovies: List<AzMediaCardItem> = emptyList(),
        val latestSeries: List<AzMediaCardItem> = emptyList(),
        val categoryRails: List<CategoryRailUi> = emptyList(),
        val referralInfo: ReferralMeDto? = null,
        val unreadNotifications: Long = 0L,
        val deviceTier: AzImageResolver.DeviceTier = AzImageResolver.DeviceTier.PHONE
    ) : AzHomeUiState() {
        val hasClaimableReward: Boolean
            get() = referralInfo?.missions.orEmpty().any {
                !it.isRewardClaimed && (it.isCompleted || ((referralInfo?.qualifiedInvites ?: 0L) >= it.requiredInvites))
            }
    }
}

@HiltViewModel
class AzHomeViewModel @Inject constructor(
    private val repository: AzAntenRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<AzHomeUiState>(AzHomeUiState.Loading)
    val uiState: StateFlow<AzHomeUiState> = _uiState.asStateFlow()

    init {
        loadHome()
    }

    fun loadHome() {
        viewModelScope.launch {
            if (_uiState.value !is AzHomeUiState.Success) {
                _uiState.value = AzHomeUiState.Loading
            }
            val tier = repository.deviceTier()

            try {
                coroutineScope {
                    val slidesDeferred = async { repository.getSlides().getOrNull().orEmpty() }
                    val livesDeferred = async {
                        repository.getLives(page = 0, size = 10).getOrNull()?.content.orEmpty()
                    }
                    val moviesDeferred = async {
                        repository.getMovies(page = 0, size = 12).getOrNull()?.content.orEmpty()
                    }
                    val seriesDeferred = async {
                        repository.getSeries(page = 0, size = 12).getOrNull()?.content.orEmpty()
                    }
                    val categoriesDeferred = async { repository.getCategories().getOrNull().orEmpty().take(4) }
                    val referralDeferred = async { repository.getMyReferral().getOrNull() }
                    val unreadDeferred = async { repository.getUnreadNotificationsCount().getOrNull() ?: 0L }
                    val continueDeferred = async { repository.getContinueWatching(12) }

                    val slides = slidesDeferred.await()
                    val lives = livesDeferred.await().map { with(repository) { it.toCardItem(tier) } }
                    val movies = moviesDeferred.await().map { with(repository) { it.toCardItem(tier) } }
                    val series = seriesDeferred.await().map { with(repository) { it.toCardItem(tier) } }
                    val categories = categoriesDeferred.await()

                    val rails = categories.map { cat ->
                        async {
                            val items = repository.getCategoryMedia(cat.id).getOrNull().orEmpty()
                                .map { with(repository) { it.toCardItem(tier) } }
                            CategoryRailUi(id = cat.id, name = cat.name, items = items)
                        }
                    }.awaitAll().filter { it.items.isNotEmpty() }

                    val referral = referralDeferred.await()
                    val unread = unreadDeferred.await()
                    val continueWatching = continueDeferred.await()

                    if (slides.isEmpty() && lives.isEmpty() && movies.isEmpty() && series.isEmpty() && rails.isEmpty()) {
                        _uiState.value = AzHomeUiState.Error("محتوایی برای نمایش یافت نشد. لطفاً اتصال اینترنت را بررسی کنید.")
                    } else {
                        _uiState.value = AzHomeUiState.Success(
                            slides = slides,
                            continueWatching = continueWatching,
                            liveItems = lives,
                            latestMovies = movies,
                            latestSeries = series,
                            categoryRails = rails,
                            referralInfo = referral,
                            unreadNotifications = unread,
                            deviceTier = tier
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.value = AzHomeUiState.Error(e.message ?: "خطا در دریافت اطلاعات صفحه اصلی")
            }
        }
    }

    fun refreshLightweight() {
        val current = _uiState.value as? AzHomeUiState.Success ?: return
        viewModelScope.launch {
            val cw = repository.getContinueWatching(12)
            val unread = repository.getUnreadNotificationsCount().getOrNull() ?: current.unreadNotifications
            val ref = repository.getMyReferral().getOrNull() ?: current.referralInfo
            _uiState.value = current.copy(
                continueWatching = cw,
                unreadNotifications = unread,
                referralInfo = ref
            )
        }
    }
}
