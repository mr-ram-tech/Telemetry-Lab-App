package com.telemetry.lab

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.metrics.performance.JankStats
import com.telemetry.lab.ui.TelemetryViewModel
import com.telemetry.lab.ui.components.TelemetryDashboard

class MainActivity : ComponentActivity() {

    private val viewModel: TelemetryViewModel by viewModels()

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Request notification permission for Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }


        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    TelemetryDashboard(viewModel)
                }
            }
        }

        // Safe JankStats initialization after DecorView exists
        val app = application as TelemetryApplication
        val collector = app.getJankStatsCollector()
        window.decorView.post {
            val jankStats = JankStats.createAndTrack(window) { frameData ->
                collector.onFrameData(frameData)
            }
            jankStats.isTrackingEnabled = true
            app.setJankStats(jankStats)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        val app = application as TelemetryApplication
        app.getJankStats()?.isTrackingEnabled = false
    }
}
