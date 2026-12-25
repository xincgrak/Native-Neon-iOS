package com.example.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import com.example.BuildConfig
import com.example.game.model.AdSuppressionPolicy
import com.example.game.model.AdSuppressionStatus
import com.example.game.model.RewardedAdTarget
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicBoolean

data class RewardedAdUiState(
    val sdkConfigured: Boolean = false,
    val coinsUnitConfigured: Boolean = false,
    val gemsUnitConfigured: Boolean = false,
    val isCoinsAdReady: Boolean = false,
    val isGemsAdReady: Boolean = false,
    val isLoadingCoinsAd: Boolean = false,
    val isLoadingGemsAd: Boolean = false,
    val isShowingAd: Boolean = false,
    val lastMessage: String? = null
)

class RewardedAdManager(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val sdkInitialized = AtomicBoolean(false)
    private var coinsRewardedAd: RewardedAd? = null
    private var gemsRewardedAd: RewardedAd? = null

    private val appId: String = BuildConfig.ADMOB_APP_ID.trim()
    private val coinsUnitId: String = BuildConfig.ADMOB_REWARDED_COINS_UNIT_ID.trim()
    private val gemsUnitId: String = BuildConfig.ADMOB_REWARDED_GEMS_UNIT_ID.trim()

    val isSdkConfigured: Boolean = appId.startsWith("ca-app-pub-") && appId.contains("~")
    private val coinsUnitConfigured: Boolean = coinsUnitId.startsWith("ca-app-pub-") && coinsUnitId.contains("/")
    private val gemsUnitConfigured: Boolean = gemsUnitId.startsWith("ca-app-pub-") && gemsUnitId.contains("/")

    private val _uiState = MutableStateFlow(
        RewardedAdUiState(
            sdkConfigured = isSdkConfigured,
            coinsUnitConfigured = coinsUnitConfigured,
            gemsUnitConfigured = gemsUnitConfigured
        )
    )
    val uiState: StateFlow<RewardedAdUiState> = _uiState.asStateFlow()

    fun preloadIfAllowed(
        permanentNoAds: Boolean,
        adFreeUntilEpochMs: Long,
        nowEpochMs: Long = System.currentTimeMillis()
    ) {
        if (AdSuppressionPolicy.areAdsDisabled(permanentNoAds, adFreeUntilEpochMs, nowEpochMs)) {
            clearCachedAds()
            return
        }
        if (!isSdkConfigured) return
        ensureMobileAdsInitialized {
            if (coinsUnitConfigured && coinsRewardedAd == null && !_uiState.value.isLoadingCoinsAd) {
                loadRewardedAd(RewardedAdTarget.GOLD_COINS_100)
            }
            if (gemsUnitConfigured && gemsRewardedAd == null && !_uiState.value.isLoadingGemsAd) {
                loadRewardedAd(RewardedAdTarget.GEMS_3)
            }
        }
    }

    fun clearCachedAds() {
        coinsRewardedAd = null
        gemsRewardedAd = null
        _uiState.update {
            it.copy(
                isCoinsAdReady = false,
                isGemsAdReady = false,
                isLoadingCoinsAd = false,
                isLoadingGemsAd = false
            )
        }
    }

    fun showRewardedAd(
        activity: Activity,
        target: RewardedAdTarget,
        permanentNoAds: Boolean,
        adFreeUntilEpochMs: Long,
        onEarnedReward: () -> Unit,
        onStatusMessage: (String) -> Unit
    ) {
        val adStatus = AdSuppressionPolicy.evaluate(permanentNoAds, adFreeUntilEpochMs)
        when (adStatus) {
            AdSuppressionStatus.PermanentlyDisabled -> {
                clearCachedAds()
                onStatusMessage("Permanent No Ads is active — advertisements are disabled.")
                return
            }
            is AdSuppressionStatus.TemporarilySuspended -> {
                clearCachedAds()
                val left = AdSuppressionPolicy.formatRemainingCountdown(adStatus.remainingMs)
                onStatusMessage("Advertisements are temporarily suspended ($left remaining).")
                return
            }
            AdSuppressionStatus.AdsEnabled -> Unit
        }

        if (!isSdkConfigured) {
            onStatusMessage("Rewarded video is currently unavailable. Please try again later.")
            return
        }
        val unitConfigured = when (target) {
            RewardedAdTarget.GOLD_COINS_100 -> coinsUnitConfigured
            RewardedAdTarget.GEMS_3 -> gemsUnitConfigured
        }
        if (!unitConfigured) {
            onStatusMessage("This video reward is temporarily unavailable.")
            return
        }

        val readyAd = when (target) {
            RewardedAdTarget.GOLD_COINS_100 -> coinsRewardedAd
            RewardedAdTarget.GEMS_3 -> gemsRewardedAd
        }
        if (readyAd == null) {
            ensureMobileAdsInitialized {
                loadRewardedAd(target)
            }
            onStatusMessage("Loading rewarded video. Try again in a moment.")
            return
        }

        var earnedReward = false
        _uiState.update { it.copy(isShowingAd = true) }
        readyAd.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                when (target) {
                    RewardedAdTarget.GOLD_COINS_100 -> coinsRewardedAd = null
                    RewardedAdTarget.GEMS_3 -> gemsRewardedAd = null
                }
                _uiState.update {
                    it.copy(
                        isShowingAd = false,
                        isCoinsAdReady = coinsRewardedAd != null,
                        isGemsAdReady = gemsRewardedAd != null
                    )
                }
                if (!earnedReward) {
                    onStatusMessage("Ad closed before completion — reward not granted.")
                }
                preloadIfAllowed(permanentNoAds, adFreeUntilEpochMs)
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                when (target) {
                    RewardedAdTarget.GOLD_COINS_100 -> coinsRewardedAd = null
                    RewardedAdTarget.GEMS_3 -> gemsRewardedAd = null
                }
                _uiState.update {
                    it.copy(
                        isShowingAd = false,
                        isCoinsAdReady = coinsRewardedAd != null,
                        isGemsAdReady = gemsRewardedAd != null
                    )
                }
                onStatusMessage("Rewarded ad failed to display: ${adError.message}")
            }
        }

        readyAd.show(activity) {
            earnedReward = true
            onEarnedReward()
        }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private fun ensureMobileAdsInitialized(onReady: () -> Unit) {
        if (!isSdkConfigured) return
        runOnMain {
            if (sdkInitialized.compareAndSet(false, true)) {
                MobileAds.initialize(appContext) {
                    runOnMain(onReady)
                }
            } else {
                onReady()
            }
        }
    }

    private fun loadRewardedAd(target: RewardedAdTarget) {
        runOnMain {
            val unitId = when (target) {
                RewardedAdTarget.GOLD_COINS_100 -> coinsUnitId
                RewardedAdTarget.GEMS_3 -> gemsUnitId
            }
            _uiState.update {
                when (target) {
                    RewardedAdTarget.GOLD_COINS_100 -> it.copy(isLoadingCoinsAd = true)
                    RewardedAdTarget.GEMS_3 -> it.copy(isLoadingGemsAd = true)
                }
            }
            RewardedAd.load(
                appContext,
                unitId,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        when (target) {
                            RewardedAdTarget.GOLD_COINS_100 -> coinsRewardedAd = ad
                            RewardedAdTarget.GEMS_3 -> gemsRewardedAd = ad
                        }
                        _uiState.update {
                            when (target) {
                                RewardedAdTarget.GOLD_COINS_100 -> it.copy(
                                    isLoadingCoinsAd = false,
                                    isCoinsAdReady = true,
                                    lastMessage = null
                                )
                                RewardedAdTarget.GEMS_3 -> it.copy(
                                    isLoadingGemsAd = false,
                                    isGemsAdReady = true,
                                    lastMessage = null
                                )
                            }
                        }
                    }

                    override fun onAdFailedToLoad(loadError: LoadAdError) {
                        when (target) {
                            RewardedAdTarget.GOLD_COINS_100 -> coinsRewardedAd = null
                            RewardedAdTarget.GEMS_3 -> gemsRewardedAd = null
                        }
                        _uiState.update {
                            when (target) {
                                RewardedAdTarget.GOLD_COINS_100 -> it.copy(
                                    isLoadingCoinsAd = false,
                                    isCoinsAdReady = false,
                                    lastMessage = loadError.message
                                )
                                RewardedAdTarget.GEMS_3 -> it.copy(
                                    isLoadingGemsAd = false,
                                    isGemsAdReady = false,
                                    lastMessage = loadError.message
                                )
                            }
                        }
                    }
                }
            )
        }
    }
}
