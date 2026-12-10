package com.example.billing

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

private const val TAG = "PlayBillingManager"

class PlayBillingManager(
    context: Context,
    private val userId: String,
    private val scope: CoroutineScope,
    private val onSubscriptionSynced: (active: Boolean, validUntilMillis: Long) -> Unit,
    private val onBillingMessage: (String) -> Unit
) {
    companion object {
        const val SUBSCRIPTION_PRODUCT_ID = "uslugi_bg_pro_monthly"
        const val THIRTY_DAYS_MS = 30L * 24L * 60L * 60L * 1000L

        fun openManageSubscriptions(context: Context) {
            val uri = Uri.parse(
                "https://play.google.com/store/account/subscriptions?sku=$SUBSCRIPTION_PRODUCT_ID&package=${context.packageName}"
            )
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching {
                context.startActivity(intent)
            }.onFailure {
                val fallback = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/account/subscriptions")
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                runCatching { context.startActivity(fallback) }
            }
        }
    }

    private val appContext = context.applicationContext

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingResponseCode.OK -> {
                val list = purchases.orEmpty()
                if (list.isNotEmpty()) {
                    scope.launch {
                        handlePurchases(list, notifyActivation = true)
                    }
                }
            }

            BillingResponseCode.USER_CANCELED -> {
                onBillingMessage("Покупката в Google Play беше отменена.")
            }

            BillingResponseCode.ITEM_ALREADY_OWNED -> {
                scope.launch {
                    syncExistingSubscriptions(deactivateIfMissing = false, showFeedback = true)
                }
            }

            BillingResponseCode.BILLING_UNAVAILABLE -> {
                onBillingMessage("Google Play Billing не е наличен на това устройство.")
            }

            else -> {
                onBillingMessage(
                    "Грешка при Google Play плащане (${billingResult.responseCode}): " +
                        billingResult.debugMessage.ifBlank { "опитайте отново." }
                )
            }
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build()
        )
        .enableAutoServiceReconnection()
        .build()

    private suspend fun ensureConnected(): BillingResult {
        if (billingClient.isReady) {
            return BillingResult.newBuilder().setResponseCode(BillingResponseCode.OK).build()
        }
        val deferred = CompletableDeferred<BillingResult>()
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (!deferred.isCompleted) {
                    deferred.complete(billingResult)
                }
            }

            override fun onBillingServiceDisconnected() {
                if (!deferred.isCompleted) {
                    deferred.complete(
                        BillingResult.newBuilder()
                            .setResponseCode(BillingResponseCode.SERVICE_DISCONNECTED)
                            .setDebugMessage("Връзката с Google Play беше прекъсната.")
                            .build()
                    )
                }
            }
        })
        return deferred.await()
    }

    suspend fun syncExistingSubscriptions(
        deactivateIfMissing: Boolean = false,
        showFeedback: Boolean = false
    ) {
        val connectResult = runCatching { ensureConnected() }.getOrElse { err ->
            Log.w(TAG, "Billing connect error", err)
            if (showFeedback) {
                onBillingMessage("Неуспешно свързване с Google Play Billing.")
            }
            return
        }
        if (connectResult.responseCode != BillingResponseCode.OK) {
            if (showFeedback) {
                onBillingMessage(
                    if (connectResult.responseCode == BillingResponseCode.BILLING_UNAVAILABLE) {
                        "Google Play Billing не е наличен на това устройство."
                    } else {
                        "Неуспешно свързване с Google Play (${connectResult.responseCode})."
                    }
                )
            }
            return
        }

        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()

        val (queryResult, purchases) = suspendCancellableCoroutine<Pair<BillingResult, List<Purchase>>> { cont ->
            billingClient.queryPurchasesAsync(params) { result, list ->
                if (cont.isActive) {
                    cont.resume(result to list)
                }
            }
        }

        if (queryResult.responseCode != BillingResponseCode.OK) {
            if (showFeedback) {
                onBillingMessage("Грешка при проверка на абонамента в Google Play (${queryResult.responseCode}).")
            }
            return
        }

        val matching = purchases.filter { SUBSCRIPTION_PRODUCT_ID in it.products }
        val activePurchased = matching.firstOrNull { it.purchaseState == Purchase.PurchaseState.PURCHASED }
        when {
            activePurchased != null -> {
                handlePurchases(listOf(activePurchased), notifyActivation = showFeedback)
            }
            matching.any { it.purchaseState == Purchase.PurchaseState.PENDING } -> {
                if (showFeedback) {
                    onBillingMessage("Плащането в Google Play все още се обработва.")
                }
            }
            else -> {
                if (deactivateIfMissing) {
                    onSubscriptionSynced(false, 0L)
                }
                if (showFeedback) {
                    onBillingMessage("Няма намерен активен абонамент в Google Play.")
                }
            }
        }
    }

    suspend fun launchSubscriptionPurchase(activity: Activity?) {
        if (activity == null) {
            onBillingMessage("Не може да се отвори Google Play Billing без активен екран.")
            return
        }

        val connectResult = runCatching { ensureConnected() }.getOrElse { err ->
            Log.w(TAG, "Billing connect error", err)
            onBillingMessage("Неуспешно свързване с Google Play Billing.")
            return
        }

        if (connectResult.responseCode != BillingResponseCode.OK) {
            onBillingMessage(
                if (connectResult.responseCode == BillingResponseCode.BILLING_UNAVAILABLE) {
                    "Google Play Billing не е наличен на това устройство. Влезте в Google Play Store, за да активирате абонамента (4,99 € / месец)."
                } else {
                    "Google Play Billing не успя да се свърже (код ${connectResult.responseCode})."
                }
            )
            return
        }

        val productList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(SUBSCRIPTION_PRODUCT_ID)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        )
        val queryParams = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        val (detailsResult, productDetailsList) = suspendCancellableCoroutine<Pair<BillingResult, List<ProductDetails>>> { cont ->
            billingClient.queryProductDetailsAsync(queryParams) { result, details ->
                if (cont.isActive) {
                    cont.resume(result to details.productDetailsList)
                }
            }
        }

        if (detailsResult.responseCode != BillingResponseCode.OK) {
            onBillingMessage("Грешка при зареждане на плана от Google Play (${detailsResult.responseCode}).")
            return
        }

        val productDetails = productDetailsList.firstOrNull()
        val offers = productDetails?.subscriptionOfferDetails.orEmpty()
        val selectedOffer = offers.firstOrNull { offer ->
            offer.pricingPhases.pricingPhaseList.any { it.priceAmountMicros == 0L }
        } ?: offers.firstOrNull()
        val offerToken = selectedOffer?.offerToken
        if (productDetails == null || offerToken.isNullOrBlank()) {
            onBillingMessage(
                "Абонаментният план (4,99 € / месец) все още не е активиран в Google Play Console за ID „$SUBSCRIPTION_PRODUCT_ID“."
            )
            return
        }

        val flowParamsBuilder = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(productDetails)
                        .setOfferToken(offerToken)
                        .build()
                )
            )
        if (userId.isNotBlank()) {
            flowParamsBuilder.setObfuscatedAccountId(userId.take(64))
        }

        val launchResult = withContext(Dispatchers.Main) {
            billingClient.launchBillingFlow(activity, flowParamsBuilder.build())
        }
        if (launchResult.responseCode != BillingResponseCode.OK) {
            onBillingMessage(
                "Google Play Billing не успя да стартира покупката (код ${launchResult.responseCode})."
            )
        }
    }

    private suspend fun handlePurchases(purchases: List<Purchase>, notifyActivation: Boolean) {
        val activePurchase = purchases.firstOrNull {
            SUBSCRIPTION_PRODUCT_ID in it.products && it.purchaseState == Purchase.PurchaseState.PURCHASED
        }
        if (activePurchase == null) {
            if (purchases.any { SUBSCRIPTION_PRODUCT_ID in it.products && it.purchaseState == Purchase.PurchaseState.PENDING }) {
                onBillingMessage("Плащането в Google Play се обработва. Абонаментът ще се активира след потвърждение.")
            }
            return
        }

        if (!activePurchase.isAcknowledged) {
            val ackParams = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(activePurchase.purchaseToken)
                .build()
            val ackResult = suspendCancellableCoroutine<BillingResult> { cont ->
                billingClient.acknowledgePurchase(ackParams) { result ->
                    if (cont.isActive) cont.resume(result)
                }
            }
            if (ackResult.responseCode != BillingResponseCode.OK) {
                onBillingMessage("Неуспешно потвърждаване на покупката в Google Play (${ackResult.responseCode}).")
                return
            }
        }

        val baseTime = maxOf(System.currentTimeMillis(), activePurchase.purchaseTime)
        val validUntil = baseTime + THIRTY_DAYS_MS
        onSubscriptionSynced(true, validUntil)
        if (notifyActivation) {
            onBillingMessage("Абонаментът (пробен период / 4,99 € на месец) е активиран през Google Play с автоматично подновяване след 1 месец.")
        }
    }

    fun endConnection() {
        runCatching { billingClient.endConnection() }
    }
}
