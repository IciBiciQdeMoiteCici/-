package com.example.billing

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.example.data.monetization.BoostPackage
import com.example.data.monetization.SubscriptionPlan
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "PlayBillingManager"

sealed interface BillingPurchaseEvent {
    data class SubmittedForVerification(
        val productId: String,
        val purchaseToken: String,
        val orderId: String,
        val isSubscription: Boolean
    ) : BillingPurchaseEvent

    data class Cancelled(val message: String) : BillingPurchaseEvent
    data class Failed(val message: String) : BillingPurchaseEvent
}

class PlayBillingManager(
    context: Context
) : PurchasesUpdatedListener {

    private val appContext = context.applicationContext

    private val _subProducts = MutableStateFlow<Map<String, ProductDetails>>(emptyMap())
    val subProducts: StateFlow<Map<String, ProductDetails>> = _subProducts.asStateFlow()

    private val _boostProducts = MutableStateFlow<Map<String, ProductDetails>>(emptyMap())
    val boostProducts: StateFlow<Map<String, ProductDetails>> = _boostProducts.asStateFlow()

    private val _billingReady = MutableStateFlow(false)
    val billingReady: StateFlow<Boolean> = _billingReady.asStateFlow()

    private val _billingStatusMessage = MutableStateFlow<String?>(null)
    val billingStatusMessage: StateFlow<String?> = _billingStatusMessage.asStateFlow()

    private val _purchaseEvents = MutableSharedFlow<BillingPurchaseEvent>(extraBufferCapacity = 8)
    val purchaseEvents: SharedFlow<BillingPurchaseEvent> = _purchaseEvents.asSharedFlow()

    @Volatile
    private var lastAttemptedProductId: String = ""

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .enableAutoServiceReconnection()
        .build()

    fun startConnection() {
        if (billingClient.isReady) {
            queryCatalog()
            return
        }
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    _billingReady.value = true
                    _billingStatusMessage.value = null
                    queryCatalog()
                } else {
                    _billingReady.value = false
                    _billingStatusMessage.value =
                        "Google Play Billing не е наличен в тази среда (${result.debugMessage.ifBlank { "код ${result.responseCode}" }})."
                    Log.w(TAG, "Billing setup error: ${result.responseCode} ${result.debugMessage}")
                }
            }

            override fun onBillingServiceDisconnected() {
                _billingReady.value = false
                Log.w(TAG, "Billing service disconnected")
            }
        })
    }

    fun queryCatalog() {
        if (!billingClient.isReady) return

        val subIds = SubscriptionPlan.entries
            .map { it.playProductId }
            .filter { it.isNotBlank() }
        if (subIds.isNotEmpty()) {
            val subQuery = QueryProductDetailsParams.newBuilder()
                .setProductList(
                    subIds.map { id ->
                        QueryProductDetailsParams.Product.newBuilder()
                            .setProductId(id)
                            .setProductType(BillingClient.ProductType.SUBS)
                            .build()
                    }
                )
                .build()
            billingClient.queryProductDetailsAsync(subQuery) { billingResult, queryResult ->
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    _subProducts.value = queryResult.productDetailsList.associateBy { it.productId }
                } else {
                    Log.w(TAG, "Sub product query failed: ${billingResult.responseCode}")
                }
            }
        }

        val inAppIds = BoostPackage.entries.map { it.playProductId }
        val inAppQuery = QueryProductDetailsParams.newBuilder()
            .setProductList(
                inAppIds.map { id ->
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(id)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                }
            )
            .build()
        billingClient.queryProductDetailsAsync(inAppQuery) { billingResult, queryResult ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                _boostProducts.value = queryResult.productDetailsList.associateBy { it.productId }
            } else {
                Log.w(TAG, "In-app product query failed: ${billingResult.responseCode}")
            }
        }
    }

    fun launchSubscriptionPurchase(activity: Activity, plan: SubscriptionPlan): Boolean {
        val productId = plan.playProductId
        if (productId.isBlank()) return false
        val details = _subProducts.value[productId]
        if (!billingClient.isReady || details == null) {
            _purchaseEvents.tryEmit(
                BillingPurchaseEvent.Failed(
                    "Абонаментният продукт „${plan.displayName}“ (${productId}) все още не е активиран в Google Play Console за това устройство."
                )
            )
            return false
        }
        val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
        if (offerToken.isNullOrBlank()) {
            _purchaseEvents.tryEmit(
                BillingPurchaseEvent.Failed("Липсва оферта за абонамент в Google Play за ${plan.displayName}.")
            )
            return false
        }
        lastAttemptedProductId = productId
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(details)
                        .setOfferToken(offerToken)
                        .build()
                )
            )
            .build()
        val result = billingClient.launchBillingFlow(activity, params)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _purchaseEvents.tryEmit(
                BillingPurchaseEvent.Failed("Неуспешно стартиране на плащане в Google Play (код ${result.responseCode}).")
            )
            return false
        }
        return true
    }

    fun launchBoostPurchase(activity: Activity, pkg: BoostPackage): Boolean {
        val productId = pkg.playProductId
        val details = _boostProducts.value[productId]
        if (!billingClient.isReady || details == null) {
            _purchaseEvents.tryEmit(
                BillingPurchaseEvent.Failed(
                    "Продуктът за издигане „${pkg.title}“ ($productId) не е наличен в Google Play на това устройство."
                )
            )
            return false
        }
        lastAttemptedProductId = productId
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(details)
                        .build()
                )
            )
            .build()
        val result = billingClient.launchBillingFlow(activity, params)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _purchaseEvents.tryEmit(
                BillingPurchaseEvent.Failed("Неуспешно стартиране на плащане в Google Play (код ${result.responseCode}).")
            )
            return false
        }
        return true
    }

    override fun onPurchasesUpdated(
        billingResult: BillingResult,
        purchases: MutableList<com.android.billingclient.api.Purchase>?
    ) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases.orEmpty().forEach { purchase ->
                    val productId = purchase.products.firstOrNull().orEmpty().ifBlank { lastAttemptedProductId }
                    val isSub = SubscriptionPlan.fromProductId(productId) != null
                    _purchaseEvents.tryEmit(
                        BillingPurchaseEvent.SubmittedForVerification(
                            productId = productId,
                            purchaseToken = purchase.purchaseToken,
                            orderId = purchase.orderId.orEmpty(),
                            isSubscription = isSub
                        )
                    )
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _purchaseEvents.tryEmit(BillingPurchaseEvent.Cancelled("Плащането беше отменено."))
            }
            else -> {
                _purchaseEvents.tryEmit(
                    BillingPurchaseEvent.Failed(
                        "Плащането в Google Play не завърши (код ${billingResult.responseCode})."
                    )
                )
            }
        }
    }

    fun endConnection() {
        runCatching { billingClient.endConnection() }
    }
}
