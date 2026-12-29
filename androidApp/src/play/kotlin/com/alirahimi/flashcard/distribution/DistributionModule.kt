package com.alirahimi.flashcard.distribution

import android.app.Activity
import com.alirahimi.flashcard.core.domain.model.DistributionFlavor
import com.alirahimi.flashcard.core.domain.model.SupportLinks
import com.alirahimi.flashcard.core.domain.monetization.AdManager
import com.alirahimi.flashcard.core.domain.monetization.BillingManager
import com.alirahimi.flashcard.core.domain.monetization.SupportProvider
import com.alirahimi.flashcard.core.monetization.BannerAdRenderer
import org.koin.android.ext.koin.androidContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.koin.core.module.Module
import org.koin.dsl.module

class PlaySupportProvider : SupportProvider {
    override val flavor: DistributionFlavor = DistributionFlavor.PLAY
    override val links: SupportLinks = SupportLinks()
    override val showExternalDonationLinks: Boolean = false
}

private val playDistributionModule = module {
    single { ActivityHolder() }
    single { PlayAdManager(androidContext(), get()) }
    single<AdManager> { get<PlayAdManager>() }
    single<BillingManager> { PlayBillingManager(androidContext(), get()) }
    single<SupportProvider> { PlaySupportProvider() }
    single<BannerAdRenderer> { AdMobBannerAdRenderer() }
}

private object PlayLifecycleBridge : KoinComponent {
    val activityHolder: ActivityHolder by inject()
    val adManager: PlayAdManager by inject()
    val billingManager: BillingManager by inject()
}

fun distributionKoinModules(): List<Module> = listOf(playDistributionModule)

fun onMainActivityCreated(activity: Activity) {
    PlayLifecycleBridge.activityHolder.set(activity)
    PlayLifecycleBridge.adManager.requestConsentAndInitialize(activity)
    PlayLifecycleBridge.billingManager.refreshPurchases()
}

fun onMainActivityDestroyed(activity: Activity) {
    PlayLifecycleBridge.activityHolder.clear(activity)
}
