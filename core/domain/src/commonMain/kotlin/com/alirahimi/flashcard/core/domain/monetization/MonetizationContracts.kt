package com.alirahimi.flashcard.core.domain.monetization

import com.alirahimi.flashcard.core.domain.EmptyResult
import com.alirahimi.flashcard.core.domain.Error
import com.alirahimi.flashcard.core.domain.model.DistributionFlavor
import com.alirahimi.flashcard.core.domain.model.PurchaseEntitlements
import com.alirahimi.flashcard.core.domain.model.SupportLinks
import com.alirahimi.flashcard.core.domain.model.SupportProduct
import kotlinx.coroutines.flow.StateFlow

enum class MonetizationError : Error {
    UNAVAILABLE,
    USER_CANCELLED,
    NETWORK_ERROR,
    AD_NOT_READY,
    UNKNOWN
}

interface AdManager {
    val isAdsEnabled: Boolean
    val canRequestAds: StateFlow<Boolean>
    val isPrivacyOptionsRequired: StateFlow<Boolean>
    val isRewardedAdReady: StateFlow<Boolean>

    fun preloadRewardedAd()
    suspend fun showRewardedAd(): EmptyResult<MonetizationError>
    fun openPrivacyOptions()
}

interface BillingManager {
    val entitlements: StateFlow<PurchaseEntitlements>
    val isBillingSupported: Boolean

    fun refreshPurchases()
    suspend fun purchase(product: SupportProduct): EmptyResult<MonetizationError>
    suspend fun restorePurchases(): EmptyResult<MonetizationError>
}

interface SupportProvider {
    val flavor: DistributionFlavor
    val links: SupportLinks
    val showExternalDonationLinks: Boolean
}

interface AnalyticsTracker {
    fun trackEvent(name: String, params: Map<String, String> = emptyMap())
}

interface ReminderScheduler {
    fun scheduleDailyReminder(hourOfDay: Int)
    fun cancelDailyReminder()
}
