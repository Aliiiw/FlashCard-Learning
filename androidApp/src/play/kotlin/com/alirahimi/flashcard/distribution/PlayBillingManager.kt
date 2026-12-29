package com.alirahimi.flashcard.distribution

import android.content.Context
import com.alirahimi.flashcard.core.domain.EmptyResult
import com.alirahimi.flashcard.core.domain.Result
import com.alirahimi.flashcard.core.domain.model.PurchaseEntitlements
import com.alirahimi.flashcard.core.domain.model.SupportProduct
import com.alirahimi.flashcard.core.domain.monetization.BillingManager
import com.alirahimi.flashcard.core.domain.monetization.MonetizationError
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class PlayBillingManager(
    context: Context,
    private val activityHolder: ActivityHolder
) : BillingManager, PurchasesUpdatedListener {

    private val _entitlements = MutableStateFlow(PurchaseEntitlements())
    override val entitlements: StateFlow<PurchaseEntitlements> = _entitlements.asStateFlow()
    override val isBillingSupported: Boolean = true

    private val productDetailsMap = mutableMapOf<String, ProductDetails>()
    private var pendingPurchaseContinuation: CancellableContinuation<EmptyResult<MonetizationError>>? = null

    private val billingClient: BillingClient = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    init {
        connectAndSync()
    }

    private fun connectAndSync(onConnected: (() -> Unit)? = null) {
        if (billingClient.isReady) {
            onConnected?.invoke()
            return
        }
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    queryProducts()
                    queryOwnedPurchases()
                    onConnected?.invoke()
                }
            }

            override fun onBillingServiceDisconnected() = Unit
        })
    }

    override fun refreshPurchases() {
        connectAndSync {
            queryProducts()
            queryOwnedPurchases()
        }
    }

    private fun queryProducts() {
        val productList = SupportProduct.entries.map { product ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(product.productId)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, productDetailsResult ->
            if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) return@queryProductDetailsAsync
            productDetailsResult.productDetailsList.forEach { details ->
                productDetailsMap[details.productId] = details
            }
            _entitlements.update { current ->
                current.copy(
                    proPriceLabel = productDetailsMap[SupportProduct.REMOVE_ADS_PRO.productId]
                        ?.oneTimePurchaseOfferDetails?.formattedPrice,
                    smallCoffeePriceLabel = productDetailsMap[SupportProduct.TIP_COFFEE_SMALL.productId]
                        ?.oneTimePurchaseOfferDetails?.formattedPrice,
                    largeCoffeePriceLabel = productDetailsMap[SupportProduct.TIP_COFFEE_LARGE.productId]
                        ?.oneTimePurchaseOfferDetails?.formattedPrice
                )
            }
        }
    }

    private fun queryOwnedPurchases(onDone: ((Boolean) -> Unit)? = null) {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        billingClient.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val hasPro = purchases.any { purchase ->
                    purchase.purchaseState == Purchase.PurchaseState.PURCHASED &&
                        purchase.products.contains(SupportProduct.REMOVE_ADS_PRO.productId)
                }
                purchases.forEach { handlePurchaseFulfillment(it, notifyPending = false) }
                _entitlements.update { it.copy(isPro = hasPro) }
                onDone?.invoke(true)
            } else {
                onDone?.invoke(false)
            }
        }
    }

    override suspend fun purchase(product: SupportProduct): EmptyResult<MonetizationError> {
        val activity = activityHolder.get() ?: return Result.Error(MonetizationError.UNAVAILABLE)
        val details = productDetailsMap[product.productId]
            ?: run {
                refreshPurchases()
                return Result.Error(MonetizationError.UNAVAILABLE)
            }

        return suspendCancellableCoroutine { cont ->
            pendingPurchaseContinuation = cont
            val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(details)
                .build()
            val flowParams = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(listOf(productParams))
                .build()
            val result = billingClient.launchBillingFlow(activity, flowParams)
            if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                pendingPurchaseContinuation = null
                if (cont.isActive) {
                    cont.resume(Result.Error(MonetizationError.UNKNOWN))
                }
            }
        }
    }

    override suspend fun restorePurchases(): EmptyResult<MonetizationError> {
        return suspendCancellableCoroutine { cont ->
            connectAndSync {
                queryOwnedPurchases { ok ->
                    if (cont.isActive) {
                        cont.resume(if (ok) Result.Success(Unit) else Result.Error(MonetizationError.NETWORK_ERROR))
                    }
                }
            }
        }
    }

    override fun onPurchasesUpdated(
        billingResult: BillingResult,
        purchases: MutableList<Purchase>?
    ) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases.orEmpty().forEach { purchase ->
                    handlePurchaseFulfillment(purchase, notifyPending = true)
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                finishPending(Result.Error(MonetizationError.USER_CANCELLED))
            }
            else -> {
                finishPending(Result.Error(MonetizationError.UNKNOWN))
            }
        }
    }

    private fun handlePurchaseFulfillment(purchase: Purchase, notifyPending: Boolean) {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return

        val isProProduct = purchase.products.contains(SupportProduct.REMOVE_ADS_PRO.productId)
        val isTipProduct = purchase.products.contains(SupportProduct.TIP_COFFEE_SMALL.productId) ||
            purchase.products.contains(SupportProduct.TIP_COFFEE_LARGE.productId)

        if (isProProduct) {
            _entitlements.update { it.copy(isPro = true) }
            if (!purchase.isAcknowledged) {
                val ackParams = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()
                billingClient.acknowledgePurchase(ackParams) {
                    if (notifyPending) finishPending(Result.Success(Unit))
                }
            } else if (notifyPending) {
                finishPending(Result.Success(Unit))
            }
        } else if (isTipProduct) {
            val consumeParams = ConsumeParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            billingClient.consumeAsync(consumeParams) { result, _ ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    _entitlements.update { it.copy(tipsGivenCount = it.tipsGivenCount + 1) }
                    if (notifyPending) finishPending(Result.Success(Unit))
                } else if (notifyPending) {
                    finishPending(Result.Error(MonetizationError.UNKNOWN))
                }
            }
        }
    }

    private fun finishPending(result: EmptyResult<MonetizationError>) {
        val cont = pendingPurchaseContinuation
        pendingPurchaseContinuation = null
        if (cont != null && cont.isActive) {
            cont.resume(result)
        }
    }
}
