package com.example.data

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "LinguaLinkBilling"

const val PRODUCT_ID_PLUS_MONTHLY = "lingualink_plus_monthly"

data class BillingState(
    val isConnected: Boolean = false,
    val isSubscribed: Boolean = false,
    val isBusy: Boolean = false,
    val productLoaded: Boolean = false,
    val formattedPrice: String = "$4.99",
    val statusMessage: String? = null
)

data class SubscriptionReceiptRecord(
    val productId: String,
    val purchaseToken: String,
    val orderId: String,
    val acknowledged: Boolean,
    val autoRenewing: Boolean,
    val purchaseTimeMillis: Long
)

/**
 * Production Google Play Billing wrapper for the optional LinguaLink Plus ($4.99/mo) subscription.
 * - Handles connection, ProductDetails lookup, purchase launch, acknowledgment, and restore.
 * - Never grants free access on error or cancellation.
 */
class LinguaLinkBillingManager(
    context: Context,
    private val onPurchaseVerified: (SubscriptionReceiptRecord) -> Unit = {}
) : PurchasesUpdatedListener {

    private val appContext = context.applicationContext
    private var productDetails: ProductDetails? = null
    private var offerToken: String? = null

    private val _state = MutableStateFlow(BillingState())
    val state: StateFlow<BillingState> = _state.asStateFlow()

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    fun startConnection() {
        if (billingClient.isReady) {
            queryProductDetails()
            queryActiveSubscriptions(silent = true)
            return
        }
        try {
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                        _state.value = _state.value.copy(isConnected = true)
                        queryProductDetails()
                        queryActiveSubscriptions(silent = true)
                    } else {
                        Log.w(TAG, "Billing setup unavailable: ${result.debugMessage}")
                        _state.value = _state.value.copy(isConnected = false)
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _state.value = _state.value.copy(isConnected = false)
                }
            })
        } catch (e: Exception) {
            Log.w(TAG, "Failed to start Play Billing connection", e)
            _state.value = _state.value.copy(isConnected = false)
        }
    }

    private fun queryProductDetails() {
        val product = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(PRODUCT_ID_PLUS_MONTHLY)
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(listOf(product))
            .build()
        billingClient.queryProductDetailsAsync(params) { result, detailsResult ->
            val detailsList = detailsResult.productDetailsList
            if (result.responseCode == BillingClient.BillingResponseCode.OK && detailsList.isNotEmpty()) {
                val details = detailsList.first()
                val offer = details.subscriptionOfferDetails?.firstOrNull()
                val price = offer?.pricingPhases?.pricingPhaseList?.lastOrNull()?.formattedPrice ?: "$4.99"
                productDetails = details
                offerToken = offer?.offerToken
                _state.value = _state.value.copy(
                    productLoaded = offer != null,
                    formattedPrice = price
                )
            } else {
                Log.i(TAG, "Subscription product '$PRODUCT_ID_PLUS_MONTHLY' not yet configured in Play Console.")
                _state.value = _state.value.copy(productLoaded = false)
            }
        }
    }

    fun launchSubscriptionFlow(activity: Activity) {
        if (!billingClient.isReady) {
            _state.value = _state.value.copy(
                statusMessage = "Google Play Billing is unavailable on this device. Install LinguaLink from Google Play to subscribe."
            )
            startConnection()
            return
        }
        val details = productDetails
        val token = offerToken
        if (details == null || token.isNullOrBlank()) {
            _state.value = _state.value.copy(
                statusMessage = "Subscription plan '$PRODUCT_ID_PLUS_MONTHLY' isn't active in Google Play Console yet. Create it at $4.99/mo before publishing."
            )
            queryProductDetails()
            return
        }
        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .setOfferToken(token)
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()
        _state.value = _state.value.copy(isBusy = true, statusMessage = null)
        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _state.value = _state.value.copy(
                isBusy = false,
                statusMessage = result.debugMessage.ifBlank { "Unable to start Google Play checkout." }
            )
        }
    }

    fun restorePurchases() {
        if (!billingClient.isReady) {
            _state.value = _state.value.copy(
                statusMessage = "Connecting to Google Play to check active subscriptions…"
            )
            startConnection()
            return
        }
        _state.value = _state.value.copy(isBusy = true, statusMessage = null)
        queryActiveSubscriptions(silent = false)
    }

    private fun queryActiveSubscriptions(silent: Boolean) {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                if (!silent) {
                    _state.value = _state.value.copy(
                        isBusy = false,
                        statusMessage = "Could not verify subscriptions with Google Play right now."
                    )
                }
                return@queryPurchasesAsync
            }
            val active = purchases.firstOrNull { purchase ->
                purchase.products.contains(PRODUCT_ID_PLUS_MONTHLY) &&
                    purchase.purchaseState == Purchase.PurchaseState.PURCHASED
            }
            if (active != null) {
                handleVerifiedPurchase(active, silent)
            } else {
                _state.value = _state.value.copy(
                    isSubscribed = false,
                    isBusy = false,
                    statusMessage = if (silent) _state.value.statusMessage else "No active LinguaLink Plus subscription found on this Google account."
                )
            }
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val list = purchases.orEmpty()
                val plusPurchase = list.firstOrNull { it.products.contains(PRODUCT_ID_PLUS_MONTHLY) }
                when {
                    plusPurchase == null -> {
                        _state.value = _state.value.copy(isBusy = false)
                    }
                    plusPurchase.purchaseState == Purchase.PurchaseState.PURCHASED -> {
                        handleVerifiedPurchase(plusPurchase, silent = false)
                    }
                    plusPurchase.purchaseState == Purchase.PurchaseState.PENDING -> {
                        _state.value = _state.value.copy(
                            isBusy = false,
                            statusMessage = "Payment is pending in Google Play. Video posting unlocks as soon as it clears."
                        )
                    }
                    else -> {
                        _state.value = _state.value.copy(isBusy = false)
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _state.value = _state.value.copy(isBusy = false, statusMessage = null)
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                queryActiveSubscriptions(silent = false)
            }
            else -> {
                _state.value = _state.value.copy(
                    isBusy = false,
                    statusMessage = result.debugMessage.ifBlank { "Google Play purchase did not complete." }
                )
            }
        }
    }

    private fun handleVerifiedPurchase(purchase: Purchase, silent: Boolean) {
        val emitRecord: (Boolean) -> Unit = { acked ->
            onPurchaseVerified(
                SubscriptionReceiptRecord(
                    productId = PRODUCT_ID_PLUS_MONTHLY,
                    purchaseToken = purchase.purchaseToken,
                    orderId = purchase.orderId.orEmpty(),
                    acknowledged = acked,
                    autoRenewing = purchase.isAutoRenewing,
                    purchaseTimeMillis = purchase.purchaseTime
                )
            )
        }
        if (purchase.isAcknowledged) {
            _state.value = _state.value.copy(
                isSubscribed = true,
                isBusy = false,
                statusMessage = if (silent) _state.value.statusMessage else "LinguaLink Plus is active! Video posting is unlocked."
            )
            emitRecord(true)
        } else {
            val ackParams = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            billingClient.acknowledgePurchase(ackParams) { ackResult ->
                val acked = ackResult.responseCode == BillingClient.BillingResponseCode.OK
                _state.value = _state.value.copy(
                    isSubscribed = acked,
                    isBusy = false,
                    statusMessage = if (acked) {
                        "LinguaLink Plus subscribed! Video posting is now unlocked."
                    } else {
                        "Subscription received — confirmation pending. Tap Restore Purchases in a moment."
                    }
                )
                if (acked) {
                    emitRecord(true)
                }
            }
        }
    }

    fun clearStatusMessage() {
        _state.value = _state.value.copy(statusMessage = null)
    }

    fun endConnection() {
        try {
            billingClient.endConnection()
        } catch (e: Exception) {
            Log.w(TAG, "Error closing billing client", e)
        }
    }
}
