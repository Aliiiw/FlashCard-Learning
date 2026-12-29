package com.alirahimi.flashcard.core.monetization

import com.alirahimi.flashcard.core.domain.EmptyResult
import com.alirahimi.flashcard.core.domain.Result
import com.alirahimi.flashcard.core.domain.model.DistributionFlavor
import com.alirahimi.flashcard.core.domain.model.PurchaseEntitlements
import com.alirahimi.flashcard.core.domain.model.SupportLinks
import com.alirahimi.flashcard.core.domain.model.SupportProduct
import com.alirahimi.flashcard.core.domain.monetization.AdManager
import com.alirahimi.flashcard.core.domain.monetization.AnalyticsTracker
import com.alirahimi.flashcard.core.domain.monetization.BillingManager
import com.alirahimi.flashcard.core.domain.monetization.MonetizationError
import com.alirahimi.flashcard.core.domain.monetization.SupportProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.dsl.module

class NoOpAdManager : AdManager {
    override val isAdsEnabled: Boolean = false
    override val canRequestAds: StateFlow<Boolean> = MutableStateFlow(false).asStateFlow()
    override val isPrivacyOptionsRequired: StateFlow<Boolean> = MutableStateFlow(false).asStateFlow()
    override val isRewardedAdReady: StateFlow<Boolean> = MutableStateFlow(false).asStateFlow()

    override fun preloadRewardedAd() = Unit
    override suspend fun showRewardedAd(): EmptyResult<MonetizationError> =
        Result.Error(MonetizationError.UNAVAILABLE)
    override fun openPrivacyOptions() = Unit
}

class NoOpBillingManager : BillingManager {
    override val entitlements: StateFlow<PurchaseEntitlements> =
        MutableStateFlow(PurchaseEntitlements(isPro = true)).asStateFlow()
    override val isBillingSupported: Boolean = false

    override fun refreshPurchases() = Unit
    override suspend fun purchase(product: SupportProduct): EmptyResult<MonetizationError> =
        Result.Error(MonetizationError.UNAVAILABLE)
    override suspend fun restorePurchases(): EmptyResult<MonetizationError> =
        Result.Success(Unit)
}

class FossSupportProvider : SupportProvider {
    override val flavor: DistributionFlavor = DistributionFlavor.FOSS
    override val links: SupportLinks = SupportLinks()
    override val showExternalDonationLinks: Boolean = true
}

class NoOpAnalyticsTracker : AnalyticsTracker {
    override fun trackEvent(name: String, params: Map<String, String>) = Unit
}

interface BannerAdRenderer {
    @androidx.compose.runtime.Composable
    fun Render(modifier: androidx.compose.ui.Modifier)
}

object NoOpBannerAdRenderer : BannerAdRenderer {
    @androidx.compose.runtime.Composable
    override fun Render(modifier: androidx.compose.ui.Modifier) = Unit
}

val defaultMonetizationModule = module {
    single<AdManager> { NoOpAdManager() }
    single<BillingManager> { NoOpBillingManager() }
    single<SupportProvider> { FossSupportProvider() }
    single<AnalyticsTracker> { NoOpAnalyticsTracker() }
    single<BannerAdRenderer> { NoOpBannerAdRenderer }
}
