package com.example.billing

import android.util.Base64
import com.android.billingclient.api.Purchase
import com.example.BuildConfig
import com.example.data.GameRepository
import com.example.game.model.ShopCatalog
import com.example.game.model.ShopProductSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

sealed interface PurchaseVerificationOutcome {
    data class Verified(
        val product: ShopProductSpec,
        val purchaseToken: String,
        val orderId: String,
        val quantity: Int,
        val purchaseTimeMs: Long
    ) : PurchaseVerificationOutcome

    data class Pending(
        val productId: String,
        val purchaseToken: String
    ) : PurchaseVerificationOutcome

    data class AlreadyProcessed(
        val productId: String,
        val purchaseToken: String
    ) : PurchaseVerificationOutcome

    data class Rejected(
        val reason: String
    ) : PurchaseVerificationOutcome
}

class PurchaseVerifier(
    private val expectedPackageName: String,
    private val repository: GameRepository,
    private val base64PublicKey: String = BuildConfig.PLAY_LICENSE_KEY.trim()
) {
    suspend fun verify(purchase: Purchase): PurchaseVerificationOutcome = withContext(Dispatchers.IO) {
        val productId = purchase.products.firstOrNull().orEmpty()
        val product = ShopCatalog.findById(productId)
        if (product == null || !product.isRealMoneyIap) {
            return@withContext PurchaseVerificationOutcome.Rejected(
                "Unknown item."
            )
        }

        if (purchase.purchaseState == Purchase.PurchaseState.PENDING) {
            return@withContext PurchaseVerificationOutcome.Pending(
                productId = product.productId,
                purchaseToken = purchase.purchaseToken
            )
        }

        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) {
            return@withContext PurchaseVerificationOutcome.Rejected(
                "Purchase is not complete."
            )
        }

        val token = purchase.purchaseToken
        if (token.isBlank()) {
            return@withContext PurchaseVerificationOutcome.Rejected("Missing receipt token.")
        }

        if (purchase.packageName.isNotBlank() && purchase.packageName != expectedPackageName) {
            return@withContext PurchaseVerificationOutcome.Rejected(
                "Receipt mismatch."
            )
        }

        if (purchase.originalJson.isBlank() || purchase.signature.isBlank()) {
            return@withContext PurchaseVerificationOutcome.Rejected(
                "Incomplete receipt."
            )
        }

        if (base64PublicKey.isNotBlank() && !verifyRsaSignature(purchase.originalJson, purchase.signature, base64PublicKey)) {
            return@withContext PurchaseVerificationOutcome.Rejected(
                "Receipt check failed."
            )
        }

        if (repository.hasProcessedPurchaseToken(token)) {
            return@withContext PurchaseVerificationOutcome.AlreadyProcessed(
                productId = product.productId,
                purchaseToken = token
            )
        }

        PurchaseVerificationOutcome.Verified(
            product = product,
            purchaseToken = token,
            orderId = purchase.orderId.orEmpty(),
            quantity = purchase.quantity.coerceAtLeast(1),
            purchaseTimeMs = purchase.purchaseTime
        )
    }

    private fun verifyRsaSignature(
        signedData: String,
        signatureBase64: String,
        encodedPublicKey: String
    ): Boolean = runCatching {
        val decodedKey = Base64.decode(encodedPublicKey, Base64.DEFAULT)
        val keySpec = X509EncodedKeySpec(decodedKey)
        val publicKey = KeyFactory.getInstance("RSA").generatePublic(keySpec)
        val sig = Signature.getInstance("SHA1withRSA")
        sig.initVerify(publicKey)
        sig.update(signedData.toByteArray(Charsets.UTF_8))
        sig.verify(Base64.decode(signatureBase64, Base64.DEFAULT))
    }.getOrDefault(false)
}
