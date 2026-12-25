package com.example.billing

import android.app.Activity
import android.content.Context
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
import com.example.data.GameRepository
import com.example.data.IapGrantResult
import com.example.game.model.PurchaseKind
import com.example.game.model.ShopCatalog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class BillingConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    READY,
    UNAVAILABLE
}

data class BillingUiState(
    val connectionStatus: BillingConnectionStatus = BillingConnectionStatus.CONNECTING,
    val statusMessage: String = "Connecting to store...",
    val localizedPrices: Map<String, String> = emptyMap(),
    val availableProductIds: Set<String> = emptySet(),
    val pendingProductIds: Set<String> = emptySet(),
    val isBusy: Boolean = false
)

class PlayBillingManager(
    context: Context,
    private val repository: GameRepository,
    private val scope: CoroutineScope,
    private val onGrantSuccess: (productId: String, summary: String) -> Unit,
    private val onUiMessage: (String) -> Unit
) {
    private val appContext = context.applicationContext
    private val verifier = PurchaseVerifier(
        expectedPackageName = appContext.packageName,
        repository = repository
    )
    private val processMutex = Mutex()
    private val productDetailsMap = mutableMapOf<String, ProductDetails>()

    private val _uiState = MutableStateFlow(BillingUiState())
    val uiState: StateFlow<BillingUiState> = _uiState.asStateFlow()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        scope.launch {
            handlePurchasesUpdated(billingResult, purchases)
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .enableAutoServiceReconnection()
        .build()

    fun connectAndRefresh() {
        if (billingClient.isReady) {
            queryProductsAndPurchases()
            return
        }
        _uiState.update {
            it.copy(
                connectionStatus = BillingConnectionStatus.CONNECTING,
                statusMessage = "Connecting to store..."
            )
        }
        runCatching {
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        _uiState.update {
                            it.copy(
                                connectionStatus = BillingConnectionStatus.READY,
                                statusMessage = "Store Ready"
                            )
                        }
                        queryProductsAndPurchases()
                    } else {
                        _uiState.update {
                            it.copy(
                                connectionStatus = BillingConnectionStatus.UNAVAILABLE,
                                statusMessage = formatBillingError(
                                    billingResult,
                                    "Store unavailable right now"
                                )
                            )
                        }
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _uiState.update {
                        it.copy(
                            connectionStatus = BillingConnectionStatus.DISCONNECTED,
                            statusMessage = "Store disconnected — retrying when needed"
                        )
                    }
                }
            })
        }.onFailure {
            _uiState.update {
                it.copy(
                    connectionStatus = BillingConnectionStatus.UNAVAILABLE,
                    statusMessage = "Store service unavailable"
                )
            }
        }
    }

    fun onResumeRefresh() {
        if (billingClient.isReady) {
            queryActivePurchases(userInitiatedRestore = false)
        } else {
            connectAndRefresh()
        }
    }

    fun restorePurchases() {
        if (!billingClient.isReady) {
            connectAndRefresh()
            onUiMessage("Connecting to store to restore eligible purchases...")
            return
        }
        _uiState.update { it.copy(isBusy = true) }
        queryActivePurchases(userInitiatedRestore = true)
    }

    fun launchPurchase(
        activity: Activity,
        productId: String,
        obfuscatedAccountId: String? = null
    ) {
        val spec = ShopCatalog.findById(productId)
        if (spec == null || !spec.isRealMoneyIap) {
            onUiMessage("Selected item is not available for purchase.")
            return
        }
        if (!billingClient.isReady) {
            connectAndRefresh()
            onUiMessage("Store is not connected on this device yet. Please check your connection and try again.")
            return
        }
        val details = productDetailsMap[productId]
        if (details == null) {
            queryProductsAndPurchases()
            onUiMessage("${spec.name} (${spec.fallbackPriceLabel}) is not available in the store yet.")
            return
        }
        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .build()
        val flowBuilder = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
        if (!obfuscatedAccountId.isNullOrBlank()) {
            flowBuilder.setObfuscatedAccountId(obfuscatedAccountId.take(64))
        }
        val launchResult = billingClient.launchBillingFlow(activity, flowBuilder.build())
        if (launchResult.responseCode != BillingClient.BillingResponseCode.OK) {
            onUiMessage(formatBillingError(launchResult, "Unable to open checkout"))
        }
    }

    private fun queryProductsAndPurchases() {
        val productIds = ShopCatalog.playBillingProductIds
        if (productIds.isEmpty()) return

        val queryProductList = productIds.map { sku ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(sku)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(queryProductList)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, queryProductDetailsResult ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val list = queryProductDetailsResult.productDetailsList
                val priceMap = mutableMapOf<String, String>()
                val availableIds = mutableSetOf<String>()
                synchronized(productDetailsMap) {
                    productDetailsMap.clear()
                    list.forEach { pd ->
                        productDetailsMap[pd.productId] = pd
                        availableIds.add(pd.productId)
                        pd.oneTimePurchaseOfferDetails?.formattedPrice?.let { price ->
                            priceMap[pd.productId] = price
                        }
                    }
                }
                _uiState.update {
                    it.copy(
                        connectionStatus = BillingConnectionStatus.READY,
                        statusMessage = if (availableIds.isEmpty()) {
                            "Store connected • Catalog updating"
                        } else {
                            "Store connected • ${availableIds.size} items ready"
                        },
                        localizedPrices = priceMap,
                        availableProductIds = availableIds
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        statusMessage = formatBillingError(billingResult, "Failed to query store products")
                    )
                }
            }
        }
        queryActivePurchases(userInitiatedRestore = false)
    }

    private fun queryActivePurchases(userInitiatedRestore: Boolean) {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        billingClient.queryPurchasesAsync(params) { billingResult, purchasesList ->
            scope.launch {
                if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
                    _uiState.update { it.copy(isBusy = false) }
                    if (userInitiatedRestore) {
                        onUiMessage(formatBillingError(billingResult, "Could not check previous purchases"))
                    }
                    return@launch
                }
                var restoredCount = 0
                val pendingIds = mutableSetOf<String>()
                processMutex.withLock {
                    purchasesList.forEach { purchase ->
                        if (purchase.purchaseState == Purchase.PurchaseState.PENDING) {
                            pendingIds.addAll(purchase.products)
                        }
                        if (processSinglePurchaseLocked(purchase)) {
                            restoredCount++
                        }
                    }
                }
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        pendingProductIds = pendingIds
                    )
                }
                if (userInitiatedRestore) {
                    if (restoredCount > 0) {
                        onUiMessage("Restored $restoredCount purchase(s).")
                    } else if (pendingIds.isNotEmpty()) {
                        onUiMessage("Payment is still pending confirmation.")
                    } else {
                        onUiMessage("No eligible purchases found to restore.")
                    }
                }
            }
        }
    }

    private suspend fun handlePurchasesUpdated(
        billingResult: BillingResult,
        purchases: List<Purchase>?
    ) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val list = purchases.orEmpty()
                val pendingIds = mutableSetOf<String>()
                processMutex.withLock {
                    list.forEach { purchase ->
                        if (purchase.purchaseState == Purchase.PurchaseState.PENDING) {
                            pendingIds.addAll(purchase.products)
                            onUiMessage("Purchase pending payment confirmation. Rewards will be granted automatically once verified.")
                        } else {
                            processSinglePurchaseLocked(purchase)
                        }
                    }
                }
                _uiState.update { state ->
                    state.copy(
                        isBusy = false,
                        pendingProductIds = (state.pendingProductIds + pendingIds).toSet()
                    )
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _uiState.update { it.copy(isBusy = false) }
                onUiMessage("Purchase cancelled.")
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                onUiMessage("Item already owned — restoring...")
                queryActivePurchases(userInitiatedRestore = true)
            }
            else -> {
                _uiState.update { it.copy(isBusy = false) }
                onUiMessage(formatBillingError(billingResult, "Purchase failed"))
            }
        }
    }

    private suspend fun processSinglePurchaseLocked(purchase: Purchase): Boolean {
        return when (val verified = verifier.verify(purchase)) {
            is PurchaseVerificationOutcome.Pending -> {
                _uiState.update { it.copy(pendingProductIds = it.pendingProductIds + verified.productId) }
                false
            }
            is PurchaseVerificationOutcome.AlreadyProcessed -> {
                _uiState.update { it.copy(pendingProductIds = it.pendingProductIds - verified.productId) }
                finalizePlayAcknowledgement(purchase, ShopCatalog.findById(verified.productId)?.kind)
                false
            }
            is PurchaseVerificationOutcome.Rejected -> {
                onUiMessage("Purchase could not be verified. Please try again.")
                false
            }
            is PurchaseVerificationOutcome.Verified -> {
                val grantResult = kotlinx.coroutines.withContext(Dispatchers.IO) {
                    repository.recordVerifiedIapPurchase(
                        product = verified.product,
                        purchaseToken = verified.purchaseToken,
                        orderId = verified.orderId,
                        quantity = verified.quantity,
                        purchaseTimeMs = verified.purchaseTimeMs
                    )
                }
                _uiState.update { it.copy(pendingProductIds = it.pendingProductIds - verified.product.productId) }
                when (grantResult) {
                    is IapGrantResult.Granted -> {
                        finalizePlayAcknowledgement(purchase, verified.product.kind)
                        onGrantSuccess(verified.product.productId, grantResult.summary)
                        true
                    }
                    IapGrantResult.AlreadyEntitled -> {
                        finalizePlayAcknowledgement(purchase, verified.product.kind)
                        onUiMessage("${verified.product.name} restored.")
                        true
                    }
                    IapGrantResult.AlreadyProcessed -> {
                        finalizePlayAcknowledgement(purchase, verified.product.kind)
                        false
                    }
                    is IapGrantResult.Rejected -> {
                        onUiMessage(grantResult.reason)
                        false
                    }
                }
            }
        }
    }

    private fun finalizePlayAcknowledgement(purchase: Purchase, kind: PurchaseKind?) {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return
        when (kind) {
            PurchaseKind.CONSUMABLE -> {
                val consumeParams = ConsumeParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()
                billingClient.consumeAsync(consumeParams) { _, _ -> }
            }
            PurchaseKind.NON_CONSUMABLE -> {
                if (!purchase.isAcknowledged) {
                    val ackParams = AcknowledgePurchaseParams.newBuilder()
                        .setPurchaseToken(purchase.purchaseToken)
                        .build()
                    billingClient.acknowledgePurchase(ackParams) { }
                }
            }
            else -> Unit
        }
    }

    private fun formatBillingError(result: BillingResult, fallback: String): String {
        return when (result.responseCode) {
            BillingClient.BillingResponseCode.BILLING_UNAVAILABLE ->
                "Store is unavailable on this device"
            BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
            BillingClient.BillingResponseCode.NETWORK_ERROR ->
                "Network unavailable. Check your connection."
            BillingClient.BillingResponseCode.ITEM_UNAVAILABLE ->
                "Item is currently unavailable."
            BillingClient.BillingResponseCode.DEVELOPER_ERROR ->
                "Store item setup pending."
            else -> fallback
        }
    }

    fun destroy() {
        runCatching {
            if (billingClient.isReady) {
                billingClient.endConnection()
            }
        }
    }
}
