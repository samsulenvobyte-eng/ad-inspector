package com.samsul.adinspector

import android.os.SystemClock
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError

/**
 * AdMob [AdListener] wrapper that automatically tracks banner requests, load latency,
 * failures, impressions, and destroyed-unshown (wasted) banners.
 */
class AdInspectorBannerListener(
    private val placement: String,
    private val delegate: AdListener? = null
) : AdListener() {

    private var requestStartedAtMs: Long = 0L
    private var loadedAtMs: Long = 0L
    private var hasUnshownLoadedAd: Boolean = false
    private var isDisposed: Boolean = false

    fun onRequestStarted() {
        isDisposed = false
        if (hasUnshownLoadedAd) {
            val lifetime = (SystemClock.elapsedRealtime() - loadedAtMs).coerceAtLeast(0L)
            AdInspector.trackDestroyedUnshown(placement, AdFormat.BANNER, lifetimeMs = lifetime)
            hasUnshownLoadedAd = false
        }
        requestStartedAtMs = SystemClock.elapsedRealtime()
        AdInspector.trackRequest(placement, AdFormat.BANNER)
    }

    fun onDisposed() {
        isDisposed = true
        if (hasUnshownLoadedAd) {
            val lifetime = (SystemClock.elapsedRealtime() - loadedAtMs).coerceAtLeast(0L)
            AdInspector.trackDestroyedUnshown(placement, AdFormat.BANNER, lifetimeMs = lifetime)
            hasUnshownLoadedAd = false
        }
    }

    override fun onAdLoaded() {
        val now = SystemClock.elapsedRealtime()
        val loadTime = if (requestStartedAtMs > 0L) (now - requestStartedAtMs).coerceAtLeast(0L) else 0L
        AdInspector.trackLoaded(placement, AdFormat.BANNER, loadTimeMs = loadTime)
        if (isDisposed) {
            // Ad finished loading after the banner was already disposed (fast screen switch / hidden view)
            AdInspector.trackDestroyedUnshown(placement, AdFormat.BANNER, lifetimeMs = 0L)
        } else {
            loadedAtMs = now
            hasUnshownLoadedAd = true
        }
        delegate?.onAdLoaded()
    }

    override fun onAdFailedToLoad(adError: LoadAdError) {
        val loadTime = if (requestStartedAtMs > 0L) {
            (SystemClock.elapsedRealtime() - requestStartedAtMs).coerceAtLeast(0L)
        } else 0L
        hasUnshownLoadedAd = false
        AdInspector.trackLoadFailed(
            placement = placement,
            format = AdFormat.BANNER,
            errorCode = adError.code,
            message = adError.message,
            loadTimeMs = loadTime
        )
        delegate?.onAdFailedToLoad(adError)
    }

    override fun onAdImpression() {
        hasUnshownLoadedAd = false
        AdInspector.trackImpression(placement, AdFormat.BANNER)
        delegate?.onAdImpression()
    }

    override fun onAdClicked() {
        delegate?.onAdClicked()
    }

    override fun onAdOpened() {
        delegate?.onAdOpened()
    }

    override fun onAdClosed() {
        delegate?.onAdClosed()
    }

    override fun onAdSwipeGestureClicked() {
        delegate?.onAdSwipeGestureClicked()
    }
}

/**
 * AdMob [FullScreenContentCallback] wrapper for Interstitial, Rewarded, and App Open ads.
 */
class AdInspectorFullScreenCallback(
    private val placement: String,
    private val format: AdFormat,
    private val delegate: FullScreenContentCallback? = null
) : FullScreenContentCallback() {

    override fun onAdImpression() {
        AdInspector.trackImpression(placement, format)
        delegate?.onAdImpression()
    }

    override fun onAdDismissedFullScreenContent() {
        delegate?.onAdDismissedFullScreenContent()
    }

    override fun onAdFailedToShowFullScreenContent(adError: AdError) {
        AdInspector.trackLoadFailed(
            placement = placement,
            format = format,
            errorCode = adError.code,
            message = "Show failed: ${adError.message}"
        )
        delegate?.onAdFailedToShowFullScreenContent(adError)
    }

    override fun onAdShowedFullScreenContent() {
        delegate?.onAdShowedFullScreenContent()
    }

    override fun onAdClicked() {
        delegate?.onAdClicked()
    }
}
