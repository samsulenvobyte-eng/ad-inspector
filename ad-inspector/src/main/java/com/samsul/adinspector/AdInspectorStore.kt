package com.samsul.adinspector

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

internal class AdInspectorStore(
    private val maxTimelineSize: Int = DEFAULT_MAX_TIMELINE_SIZE,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val nextEventId = AtomicLong(1L)
    private val _state = MutableStateFlow(AdInspectorState())
    val state: StateFlow<AdInspectorState> = _state.asStateFlow()

    fun record(
        placement: String,
        format: AdFormat,
        type: AdEventType,
        durationMs: Long = 0L,
        errorCode: Int? = null,
        detail: String? = null
    ): AdInspectorState {
        val normalizedPlacement = placement.ifBlank { format.name }
        val key = "${format.name}:$normalizedPlacement"
        val event = AdEvent(
            id = nextEventId.getAndIncrement(),
            timestampMs = clockMs(),
            placement = normalizedPlacement,
            format = format,
            type = type,
            durationMs = durationMs.coerceAtLeast(0L),
            errorCode = errorCode,
            detail = detail
        )

        var latest = _state.value
        _state.update { current ->
            val prevStats = current.placements[key] ?: AdPlacementStats(
                placement = normalizedPlacement,
                format = format
            )
            val updatedStats = when (type) {
                AdEventType.REQUEST -> prevStats.copy(requests = prevStats.requests + 1)
                AdEventType.LOADED -> prevStats.copy(
                    matched = prevStats.matched + 1,
                    totalLoadTimeMs = prevStats.totalLoadTimeMs + if (durationMs > 0L) durationMs else 0L,
                    timedLoadCount = prevStats.timedLoadCount + if (durationMs > 0L) 1 else 0
                )
                AdEventType.LOAD_FAILED -> prevStats.copy(failed = prevStats.failed + 1)
                AdEventType.IMPRESSION -> prevStats.copy(impressions = prevStats.impressions + 1)
                AdEventType.DESTROYED_UNSHOWN -> prevStats.copy(
                    destroyedUnshown = prevStats.destroyedUnshown + 1
                )
            }

            val updatedPlacements = current.placements + (key to updatedStats)
            val updatedTimeline = (listOf(event) + current.timeline).take(maxTimelineSize)
            val updatedSummary = computeSummary(updatedPlacements.values)

            AdInspectorState(
                placements = updatedPlacements,
                timeline = updatedTimeline,
                summary = updatedSummary
            ).also { latest = it }
        }
        return latest
    }

    fun reset(): AdInspectorState {
        val empty = AdInspectorState()
        _state.value = empty
        return empty
    }

    fun exportReport(appPackage: String = ""): String {
        val snapshot = _state.value
        val summary = snapshot.summary
        val dateFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

        return buildString {
            appendLine("=== Ad Inspector Report ===")
            if (appPackage.isNotBlank()) appendLine("App: $appPackage")
            appendLine(
                String.format(
                    Locale.US,
                    "Summary: Req=%d | Match=%d (%.1f%%) | Imp=%d (Show %.1f%%) | Failed=%d | Wasted=%d",
                    summary.requests,
                    summary.matched,
                    summary.matchRatePercent,
                    summary.impressions,
                    summary.showRatePercent,
                    summary.failed,
                    summary.destroyedUnshown
                )
            )
            appendLine()
            appendLine("--- By Placement ---")
            snapshot.placements.values
                .sortedWith(compareBy<AdPlacementStats> { it.showRatePercent }.thenByDescending { it.requests })
                .forEach { stat ->
                    appendLine(
                        String.format(
                            Locale.US,
                            "[%s] %s -> Req:%d Match:%d (%.0f%%) Imp:%d (Show:%.0f%%) Fail:%d Wasted:%d AvgLoad:%dms",
                            stat.format.name,
                            stat.placement,
                            stat.requests,
                            stat.matched,
                            stat.matchRatePercent,
                            stat.impressions,
                            stat.showRatePercent,
                            stat.failed,
                            stat.destroyedUnshown,
                            stat.avgLoadTimeMs
                        )
                    )
                }
            appendLine()
            appendLine("--- Recent Events (${snapshot.timeline.size}) ---")
            snapshot.timeline.take(50).forEach { event ->
                val time = dateFormat.format(Date(event.timestampMs))
                val extra = buildList {
                    if (event.durationMs > 0L) add("${event.durationMs}ms")
                    if (event.errorCode != null) add("code=${event.errorCode}")
                    if (!event.detail.isNullOrBlank()) add(event.detail)
                }.joinToString(", ")
                val suffix = if (extra.isNotEmpty()) " ($extra)" else ""
                appendLine("$time [${event.format.name}] ${event.placement} -> ${event.type.name}$suffix")
            }
        }
    }

    private fun computeSummary(stats: Collection<AdPlacementStats>): AdInspectorSummary {
        var requests = 0
        var matched = 0
        var failed = 0
        var impressions = 0
        var wasted = 0
        for (item in stats) {
            requests += item.requests
            matched += item.matched
            failed += item.failed
            impressions += item.impressions
            wasted += item.destroyedUnshown
        }
        return AdInspectorSummary(
            requests = requests,
            matched = matched,
            failed = failed,
            impressions = impressions,
            destroyedUnshown = wasted
        )
    }

    companion object {
        const val DEFAULT_MAX_TIMELINE_SIZE = 500
    }
}
