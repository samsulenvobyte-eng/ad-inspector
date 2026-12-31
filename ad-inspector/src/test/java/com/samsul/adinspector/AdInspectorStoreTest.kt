package com.samsul.adinspector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdInspectorStoreTest {

    @Test
    fun `computes match rate, show rate, waste rate, and average load time`() {
        var now = 1_000L
        val store = AdInspectorStore(clockMs = { now.also { now += 100L } })

        store.record("Banner_Result", AdFormat.BANNER, AdEventType.REQUEST)
        store.record("Banner_Result", AdFormat.BANNER, AdEventType.LOADED, durationMs = 400L)
        store.record("Banner_Result", AdFormat.BANNER, AdEventType.IMPRESSION)

        store.record("Banner_Result", AdFormat.BANNER, AdEventType.REQUEST)
        store.record("Banner_Result", AdFormat.BANNER, AdEventType.LOADED, durationMs = 600L)
        store.record("Banner_Result", AdFormat.BANNER, AdEventType.DESTROYED_UNSHOWN, durationMs = 850L)

        store.record("Banner_Result", AdFormat.BANNER, AdEventType.REQUEST)
        store.record("Banner_Result", AdFormat.BANNER, AdEventType.LOAD_FAILED, errorCode = 3, detail = "No fill")

        val state = store.state.value
        val stats = state.placements["BANNER:Banner_Result"]!!

        assertEquals(3, stats.requests)
        assertEquals(2, stats.matched)
        assertEquals(1, stats.failed)
        assertEquals(1, stats.impressions)
        assertEquals(1, stats.destroyedUnshown)
        assertEquals(500L, stats.avgLoadTimeMs)
        assertEquals(66.67f, stats.matchRatePercent, 0.1f)
        assertEquals(50.0f, stats.showRatePercent, 0.01f)
        assertEquals(50.0f, stats.wasteRatePercent, 0.01f)

        assertEquals(3, state.summary.requests)
        assertEquals(2, state.summary.matched)
        assertEquals(1, state.summary.impressions)
        assertEquals(1, state.summary.destroyedUnshown)
    }

    @Test
    fun `caps timeline size and supports reset`() {
        val store = AdInspectorStore(maxTimelineSize = 3)
        repeat(5) { idx ->
            store.record("Placement_$idx", AdFormat.INTERSTITIAL, AdEventType.REQUEST)
        }

        assertEquals(3, store.state.value.timeline.size)
        assertEquals("Placement_4", store.state.value.timeline.first().placement)

        val afterReset = store.reset()
        assertTrue(afterReset.placements.isEmpty())
        assertTrue(afterReset.timeline.isEmpty())
        assertEquals(0, afterReset.summary.requests)
    }

    @Test
    fun `export report includes summary and placement details`() {
        val store = AdInspectorStore()
        store.record("Banner_Home", AdFormat.BANNER, AdEventType.REQUEST)
        store.record("Banner_Home", AdFormat.BANNER, AdEventType.LOADED, durationMs = 250L)
        store.record("Banner_Home", AdFormat.BANNER, AdEventType.IMPRESSION)

        val report = store.exportReport("com.example.app")
        assertTrue(report.contains("com.example.app"))
        assertTrue(report.contains("Banner_Home"))
        assertTrue(report.contains("Show 100.0%"))
    }
}
