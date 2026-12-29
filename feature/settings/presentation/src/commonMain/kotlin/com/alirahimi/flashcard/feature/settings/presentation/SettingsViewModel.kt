package com.alirahimi.flashcard.feature.settings.presentation

import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alirahimi.flashcard.core.designsystem.theme.CustomThemePresets
import com.alirahimi.flashcard.core.designsystem.theme.ThemeController
import com.alirahimi.flashcard.core.designsystem.theme.ThemeMode
import com.alirahimi.flashcard.core.domain.datasource.AppPreferencesDataSource
import com.alirahimi.flashcard.core.domain.model.DistributionFlavor
import com.alirahimi.flashcard.core.domain.model.PurchaseEntitlements
import com.alirahimi.flashcard.core.domain.model.ReviewAlgorithm
import com.alirahimi.flashcard.core.domain.model.SupportLinks
import com.alirahimi.flashcard.core.domain.model.SupportProduct
import com.alirahimi.flashcard.core.domain.monetization.AdManager
import com.alirahimi.flashcard.core.domain.monetization.BillingManager
import com.alirahimi.flashcard.core.domain.monetization.MonetizationError
import com.alirahimi.flashcard.core.domain.monetization.ReminderScheduler
import com.alirahimi.flashcard.core.domain.monetization.SupportProvider
import com.alirahimi.flashcard.core.domain.onFailure
import com.alirahimi.flashcard.core.domain.onSuccess
import com.alirahimi.flashcard.core.presentation.UiText
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Stable
data class SettingsState(
    val themeMode: ThemeMode = ThemeMode.Dark,
    val customPrimaryColor: Color = CustomThemePresets.first().color,
    val algorithm: ReviewAlgorithm = ReviewAlgorithm.LEITNER,
    val isReminderEnabled: Boolean = false,
    val reminderHour: Int = 19,
    val flavor: DistributionFlavor = DistributionFlavor.FOSS,
    val showExternalDonationLinks: Boolean = true,
    val supportLinks: SupportLinks = SupportLinks(),
    val entitlements: PurchaseEntitlements = PurchaseEntitlements(),
    val isBillingSupported: Boolean = false,
    val isAdsEnabled: Boolean = false,
    val isPrivacyOptionsRequired: Boolean = false,
    val isRewardedAdReady: Boolean = false,
    val hasUnlockedExtraThemes: Boolean = false,
    val statusMessage: UiText? = null
)

sealed interface SettingsAction {
    data object OnBackClick : SettingsAction
    data class OnThemeModeSelect(val mode: ThemeMode) : SettingsAction
    data class OnCustomColorSelect(val color: Color, val index: Int) : SettingsAction
    data class OnAlgorithmSelect(val algorithm: ReviewAlgorithm) : SettingsAction
    data class OnReminderToggle(val enabled: Boolean) : SettingsAction
    data class OnReminderHourSelect(val hour: Int) : SettingsAction
    data object OnWatchRewardedAdForThemes : SettingsAction
    data class OnPurchaseClick(val product: SupportProduct) : SettingsAction
    data object OnRestorePurchasesClick : SettingsAction
    data object OnOpenPrivacyOptionsClick : SettingsAction
    data class OnOpenExternalUrl(val url: String) : SettingsAction
}

sealed interface SettingsEvent {
    data object NavigateBack : SettingsEvent
    data class OpenUrl(val url: String) : SettingsEvent
    data object RequestNotificationPermission : SettingsEvent
}

class SettingsViewModel(
    private val themeController: ThemeController,
    private val appPreferences: AppPreferencesDataSource,
    private val reminderScheduler: ReminderScheduler,
    private val adManager: AdManager,
    private val billingManager: BillingManager,
    private val supportProvider: SupportProvider
) : ViewModel() {

    private val _state = MutableStateFlow(
        SettingsState(
            themeMode = themeController.themeConfig.value.mode,
            customPrimaryColor = themeController.themeConfig.value.customPrimaryColor,
            algorithm = appPreferences.getReviewAlgorithm(),
            isReminderEnabled = appPreferences.isReminderEnabled(),
            reminderHour = appPreferences.getReminderHour(),
            flavor = supportProvider.flavor,
            showExternalDonationLinks = supportProvider.showExternalDonationLinks,
            supportLinks = supportProvider.links,
            entitlements = billingManager.entitlements.value,
            isBillingSupported = billingManager.isBillingSupported,
            isAdsEnabled = adManager.isAdsEnabled,
            isPrivacyOptionsRequired = adManager.isPrivacyOptionsRequired.value,
            isRewardedAdReady = adManager.isRewardedAdReady.value,
            hasUnlockedExtraThemes = appPreferences.hasUnlockedRewardedThemes()
        )
    )
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    private val _events = Channel<SettingsEvent>()
    val events = _events.receiveAsFlow()

    init {
        themeController.themeConfig.onEach { cfg ->
            _state.update { it.copy(themeMode = cfg.mode, customPrimaryColor = cfg.customPrimaryColor) }
        }.launchIn(viewModelScope)

        billingManager.entitlements.onEach { entitlements ->
            _state.update { it.copy(entitlements = entitlements) }
        }.launchIn(viewModelScope)

        adManager.isPrivacyOptionsRequired.onEach { required ->
            _state.update { it.copy(isPrivacyOptionsRequired = required) }
        }.launchIn(viewModelScope)

        adManager.isRewardedAdReady.onEach { ready ->
            _state.update { it.copy(isRewardedAdReady = ready) }
        }.launchIn(viewModelScope)

        if (adManager.isAdsEnabled && !billingManager.entitlements.value.isPro) {
            adManager.preloadRewardedAd()
        }
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        if (granted) {
            appPreferences.setReminderEnabled(true)
            reminderScheduler.scheduleDailyReminder(_state.value.reminderHour)
            _state.update {
                it.copy(
                    isReminderEnabled = true,
                    statusMessage = UiText.DynamicString("Daily reminder set for ${it.reminderHour}:00")
                )
            }
        } else {
            appPreferences.setReminderEnabled(false)
            reminderScheduler.cancelDailyReminder()
            _state.update {
                it.copy(
                    isReminderEnabled = false,
                    statusMessage = UiText.DynamicString("Notification permission is needed for reminders.")
                )
            }
        }
    }

    fun onAction(action: SettingsAction) {
        when (action) {
            SettingsAction.OnBackClick -> sendEvent(SettingsEvent.NavigateBack)
            is SettingsAction.OnThemeModeSelect -> themeController.setThemeMode(action.mode)
            is SettingsAction.OnCustomColorSelect -> {
                val isPremiumPreset = action.index >= FREE_CUSTOM_PRESETS_COUNT
                val unlocked = !_state.value.isAdsEnabled ||
                    _state.value.entitlements.isPro ||
                    _state.value.hasUnlockedExtraThemes
                if (isPremiumPreset && !unlocked) {
                    _state.update {
                        it.copy(statusMessage = UiText.DynamicString("Unlock extra colors via Pro or watch 1 short ad below."))
                    }
                } else {
                    themeController.setCustomPrimaryColor(action.color)
                }
            }
            is SettingsAction.OnAlgorithmSelect -> {
                appPreferences.saveReviewAlgorithm(action.algorithm)
                _state.update { it.copy(algorithm = action.algorithm) }
            }
            is SettingsAction.OnReminderToggle -> {
                if (action.enabled) {
                    sendEvent(SettingsEvent.RequestNotificationPermission)
                } else {
                    appPreferences.setReminderEnabled(false)
                    reminderScheduler.cancelDailyReminder()
                    _state.update { it.copy(isReminderEnabled = false, statusMessage = null) }
                }
            }
            is SettingsAction.OnReminderHourSelect -> {
                appPreferences.setReminderHour(action.hour)
                if (_state.value.isReminderEnabled) {
                    reminderScheduler.scheduleDailyReminder(action.hour)
                }
                _state.update {
                    it.copy(
                        reminderHour = action.hour,
                        statusMessage = if (it.isReminderEnabled) {
                            UiText.DynamicString("Reminder updated to ${action.hour}:00")
                        } else null
                    )
                }
            }
            SettingsAction.OnWatchRewardedAdForThemes -> watchRewardedAd()
            is SettingsAction.OnPurchaseClick -> purchaseProduct(action.product)
            SettingsAction.OnRestorePurchasesClick -> restorePurchases()
            SettingsAction.OnOpenPrivacyOptionsClick -> adManager.openPrivacyOptions()
            is SettingsAction.OnOpenExternalUrl -> sendEvent(SettingsEvent.OpenUrl(action.url))
        }
    }

    private fun watchRewardedAd() {
        viewModelScope.launch {
            adManager.showRewardedAd()
                .onSuccess {
                    appPreferences.setUnlockedRewardedThemes(true)
                    _state.update {
                        it.copy(
                            hasUnlockedExtraThemes = true,
                            statusMessage = UiText.DynamicString("All custom theme colors unlocked! Thank you!")
                        )
                    }
                }
                .onFailure { err ->
                    val msg = when (err) {
                        MonetizationError.AD_NOT_READY -> "Ad is loading — please try again in a moment."
                        MonetizationError.USER_CANCELLED -> "Watch the full ad to unlock extra theme colors."
                        else -> "Rewarded ad is currently unavailable."
                    }
                    _state.update { it.copy(statusMessage = UiText.DynamicString(msg)) }
                }
        }
    }

    private fun purchaseProduct(product: SupportProduct) {
        viewModelScope.launch {
            billingManager.purchase(product)
                .onSuccess {
                    val msg = when (product) {
                        SupportProduct.REMOVE_ADS_PRO -> "Pro unlocked! Ads are permanently removed."
                        else -> "Thank you for the coffee! Your support keeps this app growing."
                    }
                    _state.update { it.copy(statusMessage = UiText.DynamicString(msg)) }
                }
                .onFailure { err ->
                    if (err != MonetizationError.USER_CANCELLED) {
                        _state.update {
                            it.copy(statusMessage = UiText.DynamicString("Purchase could not be completed. Please try again."))
                        }
                    }
                }
        }
    }

    private fun restorePurchases() {
        viewModelScope.launch {
            billingManager.restorePurchases()
                .onSuccess {
                    _state.update {
                        it.copy(statusMessage = UiText.DynamicString("Purchases refreshed."))
                    }
                }
                .onFailure {
                    _state.update {
                        it.copy(statusMessage = UiText.DynamicString("Could not restore purchases."))
                    }
                }
        }
    }

    private fun sendEvent(event: SettingsEvent) {
        viewModelScope.launch { _events.send(event) }
    }

    companion object {
        const val FREE_CUSTOM_PRESETS_COUNT = 3
    }
}
