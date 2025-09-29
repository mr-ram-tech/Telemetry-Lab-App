package com.telemetry.lab.performance

import androidx.metrics.performance.FrameData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Collects and processes JankStats data for performance monitoring
 * Tracks jank percentage and frame counts over a rolling 30s window
 */
class JankStatsCollector {

    private val _jankPercentage = MutableStateFlow(0.0)

    private val _jankFrameCount = MutableStateFlow(0)

    private val _totalFrameCount = MutableStateFlow(0)


    private val frameHistory = mutableListOf<FrameDataRecord>()
    private val maxHistorySize = 1800 // ~30 seconds at 60fps

    /**
     * Processes real frame data from JankStats
     */
    fun onFrameData(frameData: FrameData) {
        val frameTimeMs = frameData.frameDurationUiNanos / 1_000_000.0
        val record = FrameDataRecord(
            timestamp = System.currentTimeMillis(),
            durationMs = frameTimeMs,
            isJanky = frameData.isJank
        )

        synchronized(frameHistory) {
            frameHistory.add(record)

            if (frameHistory.size > maxHistorySize) {
                frameHistory.removeAt(0)
            }

            updateMetrics()
        }
    }

    private fun updateMetrics() {
        val now = System.currentTimeMillis()
        val thirtySecondsAgo = now - 30_000

        val recentFrames = frameHistory.filter { it.timestamp >= thirtySecondsAgo }

        val jankFrames = recentFrames.count { it.isJanky }
        val totalFrames = recentFrames.size

        _totalFrameCount.value = totalFrames
        _jankFrameCount.value = jankFrames

        val jankPercent = if (totalFrames > 0) (jankFrames.toDouble() / totalFrames) * 100.0 else 0.0
        _jankPercentage.value = jankPercent
    }

    fun getCurrentMetrics(): PerformanceMetrics {
        return PerformanceMetrics(
            jankPercentage = _jankPercentage.value,
            jankFrameCount = _jankFrameCount.value,
            totalFrameCount = _totalFrameCount.value
        )
    }

    fun reset() {
        synchronized(frameHistory) {
            frameHistory.clear()
            _jankPercentage.value = 0.0
            _jankFrameCount.value = 0
            _totalFrameCount.value = 0
        }
    }
}

data class FrameDataRecord(
    val timestamp: Long,
    val durationMs: Double,
    val isJanky: Boolean
)

data class PerformanceMetrics(
    val jankPercentage: Double,
    val jankFrameCount: Int,
    val totalFrameCount: Int
)
