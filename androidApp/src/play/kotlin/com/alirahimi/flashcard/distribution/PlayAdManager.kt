package com.alirahimi.flashcard.distribution

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.alirahimi.flashcard.BuildConfig
import com.alirahimi.flashcard.core.domain.EmptyResult
import com.alirahimi.flashcard.core.domain.Result
import com.alirahimi.flashcard.core.domain.monetization.AdManager
import com.alirahimi.flashcard.core.domain.monetization.MonetizationError
import com.alirahimi.flashcard.core.monetization.BannerAdRenderer
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

class ActivityHolder {
    private var ref: WeakReference<Activity>? = null

    fun set(activity: Activity) {
        ref = WeakReference(activity)
    }

    fun clear(activity: Activity) {
        if (ref?.get() === activity) {
            ref = null
        }
    }

    fun get(): Activity? = ref?.get()
}

class PlayAdManager(
    private val context: Context,
    private val activityHolder: ActivityHolder
) : AdManager {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val isMobileAdsInitialized = AtomicBoolean(false)
    private var rewardedAd: RewardedAd? = null

    override val isAdsEnabled: Boolean = true

    private val _canRequestAds = MutableStateFlow(false)
    override val canRequestAds: StateFlow<Boolean> = _canRequestAds.asStateFlow()

    private val _isPrivacyOptionsRequired = MutableStateFlow(false)
    override val isPrivacyOptionsRequired: StateFlow<Boolean> = _isPrivacyOptionsRequired.asStateFlow()

    private val _isRewardedAdReady = MutableStateFlow(false)
    override val isRewardedAdReady: StateFlow<Boolean> = _isRewardedAdReady.asStateFlow()

    fun requestConsentAndInitialize(activity: Activity) {
        val consentInfo = UserMessagingPlatform.getConsentInformation(activity)
        val params = ConsentRequestParameters.Builder().build()

        consentInfo.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                    syncConsentState(consentInfo)
                }
            },
            {
                syncConsentState(consentInfo)
            }
        )

        if (consentInfo.canRequestAds()) {
            syncConsentState(consentInfo)
        }
    }

    private fun syncConsentState(consentInfo: ConsentInformation) {
        _isPrivacyOptionsRequired.value =
            consentInfo.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        val allowed = consentInfo.canRequestAds()
        _canRequestAds.value = allowed
        if (allowed && isMobileAdsInitialized.compareAndSet(false, true)) {
            MobileAds.initialize(context)
            preloadRewardedAd()
        }
    }

    override fun preloadRewardedAd() {
        if (!_canRequestAds.value || rewardedAd != null) return
        mainHandler.post {
            RewardedAd.load(
                context,
                effectiveRewardedAdUnitId(),
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                        _isRewardedAdReady.value = true
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedAd = null
                        _isRewardedAdReady.value = false
                    }
                }
            )
        }
    }

    override suspend fun showRewardedAd(): EmptyResult<MonetizationError> {
        val activity = activityHolder.get() ?: return Result.Error(MonetizationError.UNAVAILABLE)
        val ad = rewardedAd ?: run {
            preloadRewardedAd()
            return Result.Error(MonetizationError.AD_NOT_READY)
        }

        return suspendCancellableCoroutine { cont ->
            mainHandler.post {
                var earned = false
                ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                    override fun onAdDismissedFullScreenContent() {
                        rewardedAd = null
                        _isRewardedAdReady.value = false
                        preloadRewardedAd()
                        if (cont.isActive) {
                            cont.resume(
                                if (earned) Result.Success(Unit)
                                else Result.Error(MonetizationError.USER_CANCELLED)
                            )
                        }
                    }

                    override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                        rewardedAd = null
                        _isRewardedAdReady.value = false
                        preloadRewardedAd()
                        if (cont.isActive) {
                            cont.resume(Result.Error(MonetizationError.UNKNOWN))
                        }
                    }
                }

                ad.show(activity) {
                    earned = true
                }
            }
        }
    }

    override fun openPrivacyOptions() {
        val activity = activityHolder.get() ?: return
        mainHandler.post {
            UserMessagingPlatform.showPrivacyOptionsForm(activity) {
                val consentInfo = UserMessagingPlatform.getConsentInformation(activity)
                syncConsentState(consentInfo)
            }
        }
    }
}

class AdMobBannerAdRenderer : BannerAdRenderer {
    @Composable
    override fun Render(modifier: Modifier) {
        AndroidView(
            modifier = modifier.fillMaxWidth(),
            factory = { ctx ->
                val metrics = ctx.resources.displayMetrics
                val adWidthDp = (metrics.widthPixels / metrics.density).toInt().coerceAtLeast(320)
                AdView(ctx).apply {
                    adUnitId = effectiveBannerAdUnitId()
                    setAdSize(
                        AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(ctx, adWidthDp)
                    )
                    loadAd(AdRequest.Builder().build())
                }
            }
        )
    }
}

private const val GOOGLE_TEST_BANNER_ID = "ca-app-pub-3940256099942544/9214589741"
private const val GOOGLE_TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"

private fun effectiveBannerAdUnitId(): String =
    if (BuildConfig.DEBUG) GOOGLE_TEST_BANNER_ID else BuildConfig.ADMOB_BANNER_UNIT_ID

private fun effectiveRewardedAdUnitId(): String =
    if (BuildConfig.DEBUG) GOOGLE_TEST_REWARDED_ID else BuildConfig.ADMOB_REWARDED_UNIT_ID
