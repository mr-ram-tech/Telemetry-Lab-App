package com.telemetry.lab

import android.app.Application
import android.os.PowerManager
import androidx.core.content.getSystemService
import androidx.metrics.performance.JankStats
import com.telemetry.lab.performance.JankStatsCollector

class TelemetryApplication : Application() {

    private var powerManager: PowerManager? = null
    private var jankStats: JankStats? = null
    private val jankStatsCollector = JankStatsCollector()

    override fun onCreate() {
        super.onCreate()

        // Initialize PowerManager for battery saver detection
        powerManager = getSystemService()
        // JankStats is initialized from the Activity when a Window is available
    }

    fun getPowerManager(): PowerManager? = powerManager
    fun getJankStats(): JankStats? = jankStats
    fun setJankStats(jankStats: JankStats) { this.jankStats = jankStats }
    fun getJankStatsCollector(): JankStatsCollector = jankStatsCollector
}
