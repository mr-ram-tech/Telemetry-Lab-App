package com.telemetry.lab.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.telemetry.lab.ui.TelemetryViewModel
import kotlinx.coroutines.flow.combine

/**
 * Main dashboard UI for Telemetry Lab
 * Implements efficient recomposition patterns with derivedStateOf and stable keys
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelemetryDashboard(viewModel: TelemetryViewModel) {
    val isProcessing by viewModel.isProcessing.collectAsState()
    val computeLoad by viewModel.computeLoad.collectAsState()
    val frameLatency by viewModel.frameLatency.collectAsState()
    val avgLatency by viewModel.avgLatency.collectAsState()
    val jankPercentage by viewModel.jankPercentage.collectAsState()
    val jankFrameCount by viewModel.jankFrameCount.collectAsState()
    val isPowerSaveMode by viewModel.isPowerSaveMode.collectAsState()
    
    // Efficient derived states to minimize recompositions
    val latencyText by remember {
        derivedStateOf { "%.2f ms".format(frameLatency) }
    }
    
    val avgLatencyText by remember {
        derivedStateOf { "%.2f ms".format(avgLatency) }
    }
    
    val jankPercentageText by remember {
        derivedStateOf { "%.1f%%".format(jankPercentage) }
    }
    
    val jankFrameCountText by remember {
        derivedStateOf { jankFrameCount.toString() }
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        
        // Power Save Mode Banner
        if (isPowerSaveMode) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Text(
                    text = "Power-save mode",
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        
        // Title
        Text(
            text = "Telemetry Lab",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )
        
        // Start/Stop Toggle
        Button(
            onClick = {
                if (isProcessing) {
                    viewModel.stopProcessing()
                } else {
                    viewModel.startProcessing()
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isProcessing) MaterialTheme.colorScheme.error 
                                else MaterialTheme.colorScheme.primary
            )
        ) {
            if (isProcessing) {
                Text("Stop Processing")
            } else {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Start Processing")
            }
        }
        
        // Compute Load Slider
        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Compute Load: $computeLoad",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Slider(
                    value = computeLoad.toFloat(),
                    onValueChange = { viewModel.setComputeLoad(it.toInt()) },
                    valueRange = 1f..5f,
                    steps = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Controls convolution passes per frame (1-5)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        
        // Real-time Dashboard
        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Performance Metrics",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(16.dp))
                
                // Frame Latency
                MetricRow(
                    label = "Frame Latency",
                    value = latencyText,
                    unit = "ms"
                )
                
                // Average Latency
                MetricRow(
                    label = "Avg Latency",
                    value = avgLatencyText,
                    unit = "ms"
                )
                
                // Jank Percentage
                MetricRow(
                    label = "Jank % (last 30s)",
                    value = jankPercentageText,
                    unit = ""
                )
                
                // Jank Frame Count
                MetricRow(
                    label = "Jank Frames",
                    value = jankFrameCountText,
                    unit = ""
                )
            }
        }
        
        // Status Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (isProcessing) 
                    MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Status",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isProcessing) {
                        "Processing frames at ${if (isPowerSaveMode) "10" else "20"} Hz"
                    } else {
                        "Stopped"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isProcessing) 
                        MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // UI Activity Demo
        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "UI Activity",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Counter:", style = MaterialTheme.typography.bodyMedium)
                    AnimatedCounter()
                }
                AutoScrollingList(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                )
            }
        }
    }
}

@Composable
private fun MetricRow(
    label: String,
    value: String,
    unit: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = "$value$unit",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}
