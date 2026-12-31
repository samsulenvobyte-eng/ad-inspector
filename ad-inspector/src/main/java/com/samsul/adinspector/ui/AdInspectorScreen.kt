package com.samsul.adinspector.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.samsul.adinspector.AdEvent
import com.samsul.adinspector.AdEventType
import com.samsul.adinspector.AdFormat
import com.samsul.adinspector.AdInspectorState
import com.samsul.adinspector.AdInspectorSummary
import com.samsul.adinspector.AdPlacementStats
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val StatusGreen = Color(0xFF2E7D32)
private val StatusAmber = Color(0xFFEF6C00)
private val StatusRed = Color(0xFFC62828)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AdInspectorScreen(
    state: AdInspectorState,
    onBackClick: () -> Unit,
    onResetClick: () -> Unit,
    onShareClick: () -> Unit,
    onOpenAdMobInspectorClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedFormatFilter by remember { mutableStateOf<AdFormat?>(null) }

    val sortedPlacements = remember(state.placements, selectedFormatFilter) {
        state.placements.values
            .filter { selectedFormatFilter == null || it.format == selectedFormatFilter }
            .sortedWith(compareBy<AdPlacementStats> { it.showRatePercent }.thenByDescending { it.requests })
    }

    val filteredTimeline = remember(state.timeline, selectedFormatFilter) {
        state.timeline.filter { selectedFormatFilter == null || it.format == selectedFormatFilter }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Ad Inspector") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenAdMobInspectorClick) {
                        Icon(Icons.Filled.BugReport, contentDescription = "Open AdMob Inspector")
                    }
                    IconButton(onClick = onShareClick) {
                        Icon(Icons.Filled.Share, contentDescription = "Share Report")
                    }
                    IconButton(onClick = onResetClick) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Reset Stats")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SummaryHeaderCard(
                summary = state.summary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            FormatFilterRow(
                selectedFormat = selectedFormatFilter,
                onSelectFormat = { selectedFormatFilter = it },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Placements (${sortedPlacements.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Timeline (${filteredTimeline.size})") }
                )
            }

            if (selectedTab == 0) {
                PlacementList(placements = sortedPlacements)
            } else {
                EventTimelineList(events = filteredTimeline)
            }
        }
    }
}

@Composable
private fun SummaryHeaderCard(
    summary: AdInspectorSummary,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Session Overview",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                RateBadge(
                    label = String.format(Locale.US, "Show %.0f%%", summary.showRatePercent),
                    rate = summary.showRatePercent,
                    hasData = summary.matched > 0
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricColumn("Requests", summary.requests.toString())
                MetricColumn("Matched", summary.matched.toString())
                MetricColumn("Impressions", summary.impressions.toString())
                MetricColumn("Failed", summary.failed.toString())
                MetricColumn(
                    label = "Wasted",
                    value = summary.destroyedUnshown.toString(),
                    valueColor = if (summary.destroyedUnshown > 0) StatusRed else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun MetricColumn(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun FormatFilterRow(
    selectedFormat: AdFormat?,
    onSelectFormat: (AdFormat?) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            FilterChip(
                selected = selectedFormat == null,
                onClick = { onSelectFormat(null) },
                label = { Text("All") }
            )
        }
        items(AdFormat.entries) { format ->
            FilterChip(
                selected = selectedFormat == format,
                onClick = { onSelectFormat(if (selectedFormat == format) null else format) },
                label = { Text(format.name) }
            )
        }
    }
}

@Composable
private fun PlacementList(
    placements: List<AdPlacementStats>,
    modifier: Modifier = Modifier
) {
    if (placements.isEmpty()) {
        EmptyStateBox(
            message = "No ad events recorded yet.\nNavigate around the app to see per-screen Show Rate.",
            modifier = modifier
        )
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(placements, key = { "${it.format.name}:${it.placement}" }) { stat ->
            PlacementCard(stat = stat)
        }
    }
}

@Composable
private fun PlacementCard(stat: AdPlacementStats) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stat.placement,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${stat.format.name} · Avg load ${stat.avgLoadTimeMs}ms",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                RateBadge(
                    label = String.format(Locale.US, "Show %.0f%%", stat.showRatePercent),
                    rate = stat.showRatePercent,
                    hasData = stat.matched > 0
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricColumn("Req", stat.requests.toString())
                MetricColumn(
                    "Match",
                    String.format(Locale.US, "%d (%.0f%%)", stat.matched, stat.matchRatePercent)
                )
                MetricColumn("Imp", stat.impressions.toString())
                MetricColumn("Fail", stat.failed.toString())
                MetricColumn(
                    label = "Wasted",
                    value = stat.destroyedUnshown.toString(),
                    valueColor = if (stat.destroyedUnshown > 0) StatusRed else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun EventTimelineList(
    events: List<AdEvent>,
    modifier: Modifier = Modifier
) {
    if (events.isEmpty()) {
        EmptyStateBox(message = "No events in timeline.", modifier = modifier)
        return
    }

    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss.SSS", Locale.US) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        items(events, key = { it.id }) { event ->
            EventTimelineRow(event = event, formattedTime = timeFormatter.format(Date(event.timestampMs)))
            HorizontalDivider(thickness = 0.5.dp)
        }
    }
}

@Composable
private fun EventTimelineRow(
    event: AdEvent,
    formattedTime: String
) {
    val badgeColor = when (event.type) {
        AdEventType.IMPRESSION -> StatusGreen
        AdEventType.LOADED -> MaterialTheme.colorScheme.primary
        AdEventType.REQUEST -> MaterialTheme.colorScheme.secondary
        AdEventType.LOAD_FAILED, AdEventType.DESTROYED_UNSHOWN -> StatusRed
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${event.type.name} · ${event.placement}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = badgeColor
            )
            Text(
                text = formattedTime,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        val meta = buildList {
            add(event.format.name)
            if (event.durationMs > 0L) add("${event.durationMs}ms")
            if (event.errorCode != null) add("code=${event.errorCode}")
            if (!event.detail.isNullOrBlank()) add(event.detail)
        }.joinToString(" · ")
        Text(
            text = meta,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RateBadge(
    label: String,
    rate: Float,
    hasData: Boolean
) {
    val bgColor = when {
        !hasData -> MaterialTheme.colorScheme.outline
        rate >= 75f -> StatusGreen
        rate >= 50f -> StatusAmber
        else -> StatusRed
    }
    Box(
        modifier = Modifier
            .background(color = bgColor, shape = RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun EmptyStateBox(
    message: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun samplePreviewState(): AdInspectorState {
    val placements = linkedMapOf(
        "BANNER:Banner_ImagePicker" to AdPlacementStats(
            placement = "Banner_ImagePicker",
            format = AdFormat.BANNER,
            requests = 6,
            matched = 6,
            impressions = 2,
            destroyedUnshown = 4,
            totalLoadTimeMs = 2400L,
            timedLoadCount = 6
        ),
        "INTERSTITIAL:Nav_Interstitial" to AdPlacementStats(
            placement = "Nav_Interstitial",
            format = AdFormat.INTERSTITIAL,
            requests = 4,
            matched = 3,
            failed = 1,
            impressions = 3,
            totalLoadTimeMs = 1800L,
            timedLoadCount = 3
        )
    )
    return AdInspectorState(
        placements = placements,
        timeline = listOf(
            AdEvent(1L, 1_700_000_000_000L, "Banner_ImagePicker", AdFormat.BANNER, AdEventType.DESTROYED_UNSHOWN, 750L)
        ),
        summary = AdInspectorSummary(
            requests = 10,
            matched = 9,
            failed = 1,
            impressions = 5,
            destroyedUnshown = 4
        )
    )
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun AdInspectorScreenPreview() {
    val colorScheme = if (androidx.compose.foundation.isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    MaterialTheme(colorScheme = colorScheme) {
        AdInspectorScreen(
            state = samplePreviewState(),
            onBackClick = {},
            onResetClick = {},
            onShareClick = {},
            onOpenAdMobInspectorClick = {}
        )
    }
}
