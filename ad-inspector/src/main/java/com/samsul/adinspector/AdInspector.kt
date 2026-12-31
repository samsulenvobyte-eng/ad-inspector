package com.samsul.adinspector

import android.content.Context
import android.content.Intent
import android.util.Log
import com.samsul.adinspector.ui.AdInspectorActivity
import com.samsul.adinspector.ui.AdInspectorNotificationManager
import kotlinx.coroutines.flow.StateFlow

object AdInspector {

    private const val TAG = "AdInspector"

    @Volatile
    private var appContext: Context? = null

    internal val store: AdInspectorStore = AdInspectorStore()

    val state: StateFlow<AdInspectorState>
        get() = store.state

    internal fun init(context: Context) {
        val applicationContext = context.applicationContext ?: context
        appContext = applicationContext
        AdInspectorNotificationManager.ensureChannel(applicationContext)
    }

    fun trackRequest(placement: String, format: AdFormat) {
        val latest = store.record(placement = placement, format = format, type = AdEventType.REQUEST)
        logAndNotify(placement, format, AdEventType.REQUEST, latest)
    }

    fun trackLoaded(
        placement: String,
        format: AdFormat,
        loadTimeMs: Long = 0L,
        adapter: String? = null
    ) {
        val latest = store.record(
            placement = placement,
            format = format,
            type = AdEventType.LOADED,
            durationMs = loadTimeMs,
            detail = adapter
        )
        logAndNotify(placement, format, AdEventType.LOADED, latest, "${loadTimeMs}ms")
    }

    fun trackLoadFailed(
        placement: String,
        format: AdFormat,
        errorCode: Int,
        message: String? = null,
        loadTimeMs: Long = 0L
    ) {
        val latest = store.record(
            placement = placement,
            format = format,
            type = AdEventType.LOAD_FAILED,
            durationMs = loadTimeMs,
            errorCode = errorCode,
            detail = message
        )
        logAndNotify(
            placement,
            format,
            AdEventType.LOAD_FAILED,
            latest,
            "code=$errorCode ${message.orEmpty()}".trim()
        )
    }

    fun trackImpression(placement: String, format: AdFormat) {
        val latest = store.record(placement = placement, format = format, type = AdEventType.IMPRESSION)
        logAndNotify(placement, format, AdEventType.IMPRESSION, latest)
    }

    fun trackDestroyedUnshown(
        placement: String,
        format: AdFormat,
        lifetimeMs: Long = 0L
    ) {
        val latest = store.record(
            placement = placement,
            format = format,
            type = AdEventType.DESTROYED_UNSHOWN,
            durationMs = lifetimeMs
        )
        logAndNotify(
            placement,
            format,
            AdEventType.DESTROYED_UNSHOWN,
            latest,
            if (lifetimeMs > 0L) "lived ${lifetimeMs}ms" else null
        )
    }

    fun reset() {
        val empty = store.reset()
        Log.d(TAG, "Counters reset")
        appContext?.let { AdInspectorNotificationManager.update(it, empty.summary) }
    }

    fun launchUi(context: Context) {
        val intent = Intent(context, AdInspectorActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun exportReport(): String = store.exportReport(appContext?.packageName.orEmpty())

    private fun logAndNotify(
        placement: String,
        format: AdFormat,
        type: AdEventType,
        state: AdInspectorState,
        extra: String? = null
    ) {
        val s = state.summary
        val suffix = if (!extra.isNullOrBlank()) " ($extra)" else ""
        Log.d(
            TAG,
            "[${format.name}] $placement -> ${type.name}$suffix | Total Req=${s.requests} Match=${s.matched} Imp=${s.impressions} Show=${"%.0f".format(s.showRatePercent)}% Wasted=${s.destroyedUnshown}"
        )
        appContext?.let { AdInspectorNotificationManager.update(it, s) }
    }
}
