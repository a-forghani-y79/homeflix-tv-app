package ir.azanten.app.presentation.screens.subscriptions

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.azanten.app.data.remote.dto.AzSubscriptionMeDto
import ir.azanten.app.data.remote.dto.AzTierPricingDto
import ir.azanten.app.data.repository.AzAntenRepository
import ir.azanten.app.util.QrCodeGenerator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.ceil
import javax.inject.Inject

data class SubscriptionsUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val data: AzSubscriptionMeDto? = null,
    val selectedTierCode: String? = null,
    val couponCode: String = "",
    val isBuying: Boolean = false,
    val statusMessage: String? = null,
    val pendingPaymentLink: String? = null,
    val pendingPaymentQr: ImageBitmap? = null
) {
    val daysLeft: Int
        get() {
            val end = data?.endDate ?: return 0
            if (data.subscribed != true) return 0
            val endMs = if (end < 10_000_000_000L) end * 1000L else end
            val diff = endMs - System.currentTimeMillis()
            return ceil(diff / (1000.0 * 60.0 * 60.0 * 24.0)).toInt().coerceAtLeast(0)
        }
}

@HiltViewModel
class SubscriptionsViewModel @Inject constructor(
    private val repository: AzAntenRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SubscriptionsUiState())
    val uiState: StateFlow<SubscriptionsUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            repository.getMySubscription().fold(
                onSuccess = { dto ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        data = dto,
                        selectedTierCode = _uiState.value.selectedTierCode ?: dto.tiers.firstOrNull()?.tier
                    )
                },
                onFailure = { err ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = err.message ?: "خطا در دریافت اطلاعات اشتراک"
                    )
                }
            )
        }
    }

    fun selectTier(tierCode: String) {
        _uiState.value = _uiState.value.copy(selectedTierCode = tierCode, couponCode = "")
    }

    fun updateCoupon(code: String) {
        _uiState.value = _uiState.value.copy(couponCode = code)
    }

    fun clearPendingPayment() {
        _uiState.value = _uiState.value.copy(pendingPaymentLink = null, pendingPaymentQr = null)
    }

    fun buySelectedTier(onOpenExternalUrl: (String) -> Unit, isTv: Boolean) {
        val state = _uiState.value
        val tier: AzTierPricingDto = state.data?.tiers?.firstOrNull { it.tier == state.selectedTierCode } ?: return
        if (state.isBuying) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isBuying = true, statusMessage = null)
            repository.createSubscriptionOrder(
                tier = tier.tier,
                months = tier.durationMonths.coerceAtLeast(1),
                couponCode = state.couponCode
            ).fold(
                onSuccess = { res ->
                    if (res.amount == 0L) {
                        _uiState.value = _uiState.value.copy(
                            isBuying = false,
                            statusMessage = "اشتراک با موفقیت فعال شد!"
                        )
                        load()
                    } else if (!res.link.isNullOrBlank()) {
                        if (isTv) {
                            val qr = runCatching { QrCodeGenerator.generateQrBitmap(res.link) }.getOrNull()
                            _uiState.value = _uiState.value.copy(
                                isBuying = false,
                                pendingPaymentLink = res.link,
                                pendingPaymentQr = qr
                            )
                        } else {
                            _uiState.value = _uiState.value.copy(isBuying = false)
                            onOpenExternalUrl(res.link)
                        }
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isBuying = false,
                            statusMessage = "خطا در ایجاد سفارش پرداخت."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.value = _uiState.value.copy(
                        isBuying = false,
                        statusMessage = err.message ?: "خطا در ثبت سفارش اشتراک"
                    )
                }
            )
        }
    }
}
