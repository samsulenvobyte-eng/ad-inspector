package com.samsul.adinspector

enum class AdEventType {
    REQUEST,
    LOADED,
    LOAD_FAILED,
    IMPRESSION,
    DESTROYED_UNSHOWN
}

data class AdEvent(
    val id: Long,
    val timestampMs: Long,
    val placement: String,
    val format: AdFormat,
    val type: AdEventType,
    val durationMs: Long = 0L,
    val errorCode: Int? = null,
    val detail: String? = null
)

data class AdPlacementStats(
    val placement: String,
    val format: AdFormat,
    val requests: Int = 0,
    val matched: Int = 0,
    val failed: Int = 0,
    val impressions: Int = 0,
    val destroyedUnshown: Int = 0,
    val totalLoadTimeMs: Long = 0L,
    val timedLoadCount: Int = 0
) {
    val matchRatePercent: Float
        get() = if (requests == 0) 0f else (matched * 100f / requests).coerceAtMost(100f)

    val showRatePercent: Float
        get() = if (matched == 0) 0f else (impressions * 100f / matched).coerceAtMost(100f)

    val wasteRatePercent: Float
        get() = if (matched == 0) 0f else (destroyedUnshown * 100f / matched).coerceAtMost(100f)

    val avgLoadTimeMs: Long
        get() = if (timedLoadCount == 0) 0L else totalLoadTimeMs / timedLoadCount
}

data class AdInspectorSummary(
    val requests: Int = 0,
    val matched: Int = 0,
    val failed: Int = 0,
    val impressions: Int = 0,
    val destroyedUnshown: Int = 0
) {
    val matchRatePercent: Float
        get() = if (requests == 0) 0f else (matched * 100f / requests).coerceAtMost(100f)

    val showRatePercent: Float
        get() = if (matched == 0) 0f else (impressions * 100f / matched).coerceAtMost(100f)
}

data class AdInspectorState(
    val placements: Map<String, AdPlacementStats> = emptyMap(),
    val timeline: List<AdEvent> = emptyList(),
    val summary: AdInspectorSummary = AdInspectorSummary()
)
