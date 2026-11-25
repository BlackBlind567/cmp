package com.hybrid.internet.presentation.features.monitoring

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.koin.getScreenModel
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.hybrid.internet.data.model.response.UptimeBeat
import com.hybrid.internet.core.image.decodeImage
import com.hybrid.internet.presentation.components.StandardTopAppBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

private val trafficRanges = listOf("3h" to "3 hours", "12h" to "12 hours", "24h" to "24 hours",
    "7d" to "1 week", "30d" to "30 days", "180d" to "6 months")
private val uptimeRanges = listOf(12 to "12 hours", 24 to "24 hours", 168 to "1 week",
    360 to "15 days", 720 to "30 days", 1440 to "60 days")

data class PlanMonitoringScreen(val planId: Int, val circuit: String, val trafficMode: Boolean) : Screen {
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val model = getScreenModel<PlanMonitoringScreenModel>()
        val navigator = LocalNavigator.currentOrThrow
        var range by rememberSaveable { mutableStateOf("7d") }
        var hours by rememberSaveable { mutableStateOf(12) }
        var detailed by rememberSaveable { mutableStateOf(false) }
        var filterOpen by remember { mutableStateOf(false) }
        var detailsExpanded by rememberSaveable { mutableStateOf(false) }
        var activitiesExpanded by rememberSaveable { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            if (trafficMode && model.traffic == null) model.loadTraffic(planId, range, detailed)
            if (!trafficMode && model.uptime == null) model.loadUptime(planId, hours)
        }
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = { StandardTopAppBar(
                title = if (trafficMode) "Traffic usage" else "Uptime monitor",
                subtitle = circuit.ifBlank { "Plan #$planId" },
                showBack = true, onBack = { navigator.pop() }, isTitleCenter = false
            ) }
        ) { padding ->
            LazyColumn(Modifier.padding(padding).consumeWindowInsets(padding).fillMaxSize(),
                contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            OutlinedButton(onClick = { filterOpen = true }, enabled = !model.loading,
                                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                                Text(if (trafficMode) trafficRanges.first { it.first == range }.second
                                    else uptimeRanges.first { it.first == hours }.second)
                                Icon(Icons.Default.ExpandMore, "Choose time range", Modifier.size(20.dp))
                            }
                            DropdownMenu(expanded = filterOpen, onDismissRequest = { filterOpen = false }) {
                                if (trafficMode) trafficRanges.forEach { (value, label) ->
                                    DropdownMenuItem(text = { Text(label) }, onClick = {
                                        filterOpen = false
                                        range = value
                                        model.loadTraffic(planId, value, detailed)
                                    }, enabled = !model.loading)
                                } else uptimeRanges.forEach { (value, label) ->
                                    DropdownMenuItem(text = { Text(label) }, onClick = {
                                        filterOpen = false
                                        hours = value
                                        model.loadUptime(planId, value)
                                    }, enabled = !model.loading)
                                }
                            }
                        }
                        Button(onClick = {
                            if (trafficMode) model.loadTraffic(planId, range, detailed) else model.loadUptime(planId, hours)
                        }, enabled = !model.loading, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                            if (model.loading) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(if (model.loading) "Loading..." else if (trafficMode) "Load graph" else "Refresh")
                        }
                    }
                    if (trafficMode) FilterChip(selected = detailed, onClick = {
                        detailed = !detailed
                        model.loadTraffic(planId, range, detailed)
                    }, enabled = !model.loading, label = { Text("Detailed graph") })
                }
                model.error?.let { error -> item {
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(16.dp)) {
                        Text(error, Modifier.fillMaxWidth().padding(16.dp), color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                } }
                if (trafficMode) {
                    model.traffic?.let { data -> item {
                        Text("${trafficRanges.firstOrNull { it.first == data.range }?.second ?: data.range} / ${if (data.detailed) "Detailed" else "Standard"}",
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(10.dp))
                        TrafficGraph(data.graph)
                    } }
                } else {
                    model.uptime?.let { data ->
                        val monitor = data.monitor
                        val beats = monitor.beats.sortedByDescending { it.time }
                        val latest = beats.firstOrNull()
                        val status = when {
                            !monitor.active -> "Monitoring paused"
                            latest?.status == 1 -> "Online"
                            latest?.status == 0 -> "Offline"
                            else -> latest?.msg?.takeIf { it.isNotBlank() } ?: "Awaiting status"
                        }
                        item {
                            Surface(onClick = { detailsExpanded = !detailsExpanded }, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), shape = RoundedCornerShape(20.dp)) {
                                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text(status, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.primary,
                                            style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                        Icon(if (detailsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            if (detailsExpanded) "Collapse monitor details" else "Expand monitor details")
                                    }
                                    if (detailsExpanded) {
                                    Text(monitor.name ?: "Connection monitor", style = MaterialTheme.typography.titleMedium)
                                    monitor.hostname?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                                    Text("Loaded: ${uptimeRanges.firstOrNull { it.first == data.hours }?.second ?: "${data.hours} hours"}",
                                        style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Metric("24-hour uptime", monitor.uptime24h?.let { "$it%" } ?: "--", Modifier.weight(1f))
                                Metric("30-day uptime", monitor.uptime30d?.let { "$it%" } ?: "--", Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Metric("Latest ping", latest?.ping?.let { "$it ms" } ?: "--", Modifier.weight(1f))
                                Metric("Total checks", monitor.totalBeats.toString(), Modifier.weight(1f))
                            }
                        }
                        item {
                            TextButton(onClick = { activitiesExpanded = !activitiesExpanded }, modifier = Modifier.fillMaxWidth()) {
                                Text("Recent activities", modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Icon(if (activitiesExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    if (activitiesExpanded) "Collapse activities" else "Expand activities")
                            }
                        }
                        if (activitiesExpanded) {
                        if (beats.isEmpty()) item { Text("No checks available for this range.") }
                        items(beats) { beat ->
                            UptimeActivityCard(beat)
                        }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UptimeActivityCard(beat: UptimeBeat) {
    var messageExpanded by rememberSaveable(beat.id, beat.time, beat.msg) { mutableStateOf(false) }
    val message = beat.msg?.takeIf { it.isNotBlank() }
    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(when (beat.status) { 1 -> "Online"; 0 -> "Offline"; else -> "Monitor activity" },
                    modifier = Modifier.weight(1f).padding(end = 12.dp), fontWeight = FontWeight.SemiBold)
                Text(beat.ping?.let { "$it ms" } ?: "--", color = MaterialTheme.colorScheme.primary)
            }
            Text(beat.time ?: "Time unavailable", style = MaterialTheme.typography.bodySmall)
            if (message != null) {
                TextButton(onClick = { messageExpanded = !messageExpanded },
                    modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
                    Text("Message", modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    Icon(if (messageExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        if (messageExpanded) "Collapse message" else "Expand message")
                }
                if (messageExpanded) Text(message, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
            }
        }
    }
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier) {
    Surface(modifier, shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalEncodingApi::class)
@Composable
private fun TrafficGraph(graph: String) {
    var bitmap by remember(graph) { mutableStateOf<ImageBitmap?>(null) }
    var failed by remember(graph) { mutableStateOf(false) }
    var fullScreen by remember { mutableStateOf(false) }
    LaunchedEffect(graph) {
        bitmap = withContext(Dispatchers.Default) {
            runCatching { decodeImage(Base64.decode(graph.substringAfter("base64,", graph))) }.getOrNull()
        }
        failed = bitmap == null
    }
    val image = bitmap
    if (image == null) {
        Box(Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
            if (failed) Text("Graph could not be displayed. Try loading again.") else CircularProgressIndicator()
        }
    } else {
        ZoomableGraph(image, Modifier.fillMaxWidth().height(280.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Pinch to zoom / drag to pan", style = MaterialTheme.typography.bodySmall)
            IconButton(onClick = { fullScreen = true }) { Icon(Icons.Default.Fullscreen, "Expand graph") }
        }
        if (fullScreen) Dialog(onDismissRequest = { fullScreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding()) {
                ZoomableGraph(image, Modifier.fillMaxSize())
                IconButton(onClick = { fullScreen = false }, modifier = Modifier.align(Alignment.TopEnd)) {
                    Icon(Icons.Default.Close, "Close graph")
                }
            }
        }
    }
}

@Composable
private fun ZoomableGraph(image: ImageBitmap, modifier: Modifier) {
    var scale by remember(image) { mutableStateOf(1f) }
    var offset by remember(image) { mutableStateOf(Offset.Zero) }
    BoxWithConstraints(modifier.clipToBounds().background(MaterialTheme.colorScheme.surface)) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        val gestures = rememberTransformableState { zoom, pan, _ ->
            scale = (scale * zoom).coerceIn(1f, 8f)
            val maxX = width * (scale - 1f) / 2f
            val maxY = height * (scale - 1f) / 2f
            offset = Offset((offset.x + pan.x).coerceIn(-maxX, maxX), (offset.y + pan.y).coerceIn(-maxY, maxY))
        }
        Image(image, "Traffic usage graph", contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().transformable(gestures).graphicsLayer {
                scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y
            })
        if (scale > 1f) TextButton(onClick = { scale = 1f; offset = Offset.Zero }, modifier = Modifier.align(Alignment.BottomEnd)) {
            Text("Reset zoom")
        }
    }
}
