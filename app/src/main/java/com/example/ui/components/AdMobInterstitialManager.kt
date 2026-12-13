package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import com.example.BuildConfig
import com.example.R
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

object AdMobInterstitialManager {
    private const val TEST_INTERSTITIAL_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
    private const val COOLDOWN_MS = 10 * 60 * 1000L

    private val mainHandler = Handler(Looper.getMainLooper())
    private var interstitialAd: InterstitialAd? = null
    private var isLoading = false
    private var lastShownAtMillis = 0L

    private fun resolveAdUnitId(context: Context): String {
        return if (BuildConfig.DEBUG) {
            TEST_INTERSTITIAL_UNIT_ID
        } else {
            context.getString(R.string.admob_interstitial_ad_unit_id)
        }
    }

    fun preload(context: Context) {
        val appContext = context.applicationContext
        mainHandler.post {
            if (isLoading || interstitialAd != null) return@post
            isLoading = true
            val adUnitId = resolveAdUnitId(appContext)
            runCatching {
                InterstitialAd.load(
                    appContext,
                    adUnitId,
                    AdRequest.Builder().build(),
                    object : InterstitialAdLoadCallback() {
                        override fun onAdLoaded(ad: InterstitialAd) {
                            isLoading = false
                            interstitialAd = ad
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            isLoading = false
                            interstitialAd = null
                        }
                    }
                )
            }.onFailure {
                isLoading = false
            }
        }
    }

    fun showIfReady(
        activity: Activity,
        onFinished: () -> Unit,
    ) {
        val now = System.currentTimeMillis()
        val ad = interstitialAd
        val withinCooldown = (now - lastShownAtMillis) < COOLDOWN_MS

        if (ad == null || withinCooldown || activity.isFinishing || activity.isDestroyed) {
            if (ad == null) preload(activity)
            onFinished()
            return
        }

        interstitialAd = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                lastShownAtMillis = System.currentTimeMillis()
                preload(activity)
                onFinished()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                preload(activity)
                onFinished()
            }
        }
        ad.show(activity)
    }
}
