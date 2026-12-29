package com.alirahimi.flashcard.core.monetization

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alirahimi.flashcard.core.domain.monetization.AdManager
import com.alirahimi.flashcard.core.domain.monetization.BillingManager
import org.koin.compose.koinInject

@Composable
fun AdaptiveBannerAdSlot(
    modifier: Modifier = Modifier
) {
    val adManager = koinInject<AdManager>()
    val billingManager = koinInject<BillingManager>()
    val renderer = koinInject<BannerAdRenderer>()

    val canRequestAds by adManager.canRequestAds.collectAsStateWithLifecycle()
    val entitlements by billingManager.entitlements.collectAsStateWithLifecycle()

    if (adManager.isAdsEnabled && canRequestAds && !entitlements.isPro) {
        renderer.Render(modifier = modifier)
    }
}
