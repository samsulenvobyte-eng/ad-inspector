package com.samsul.adinspector

import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError

class AdInspectorBannerListener(
    @Suppress("UNUSED_PARAMETER") placement: String,
    private val delegate: AdListener? = null
) : AdListener() {

    fun onRequestStarted() = Unit
    fun onDisposed() = Unit

    override fun onAdLoaded() {
        delegate?.onAdLoaded()
    }

    override fun onAdFailedToLoad(adError: LoadAdError) {
        delegate?.onAdFailedToLoad(adError)
    }

    override fun onAdImpression() {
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

class AdInspectorFullScreenCallback(
    @Suppress("UNUSED_PARAMETER") placement: String,
    @Suppress("UNUSED_PARAMETER") format: AdFormat,
    private val delegate: FullScreenContentCallback? = null
) : FullScreenContentCallback() {

    override fun onAdImpression() {
        delegate?.onAdImpression()
    }

    override fun onAdDismissedFullScreenContent() {
        delegate?.onAdDismissedFullScreenContent()
    }

    override fun onAdFailedToShowFullScreenContent(adError: AdError) {
        delegate?.onAdFailedToShowFullScreenContent(adError)
    }

    override fun onAdShowedFullScreenContent() {
        delegate?.onAdShowedFullScreenContent()
    }

    override fun onAdClicked() {
        delegate?.onAdClicked()
    }
}
