package com.samsul.adinspector

import android.content.Context

object AdInspector {

    fun trackRequest(placement: String, format: AdFormat) = Unit

    fun trackLoaded(
        placement: String,
        format: AdFormat,
        loadTimeMs: Long = 0L,
        adapter: String? = null
    ) = Unit

    fun trackLoadFailed(
        placement: String,
        format: AdFormat,
        errorCode: Int,
        message: String? = null,
        loadTimeMs: Long = 0L
    ) = Unit

    fun trackImpression(placement: String, format: AdFormat) = Unit

    fun trackDestroyedUnshown(
        placement: String,
        format: AdFormat,
        lifetimeMs: Long = 0L
    ) = Unit

    fun reset() = Unit

    fun launchUi(context: Context) = Unit

    fun exportReport(): String = ""
}
