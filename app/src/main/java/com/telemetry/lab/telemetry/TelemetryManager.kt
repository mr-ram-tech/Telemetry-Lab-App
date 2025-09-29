package com.telemetry.lab.telemetry

import android.content.Context
import android.util.Log
import com.telemetry.lab.TelemetryApplication
import com.telemetry.lab.compute.ConvolutionEngine
import com.telemetry.lab.compute.FrameResult
import com.telemetry.lab.performance.JankStatsCollector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * Manages telemetry data flow, compute scheduling, and performance monitoring
 * Handles backpressure through Channel capacity and adaptive frame rates
 */
class TelemetryManager(private val context: Context) {

    private val application = context.applicationContext as TelemetryApplication
    private val convolutionEngine = ConvolutionEngine()
    private val jankStatsCollector: JankStatsCollector = application.getJankStatsCollector()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // State management
    private var _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private var _computeLoad = MutableStateFlow(2)
    val computeLoad: StateFlow<Int> = _computeLoad.asStateFlow()

    private var _isPowerSaveMode = MutableStateFlow(false)
    val isPowerSaveMode: StateFlow<Boolean> = _isPowerSaveMode.asStateFlow()

    // Performance data flows
    private val _frameLatency = MutableStateFlow(0.0)
    val frameLatency: StateFlow<Double> = _frameLatency.asStateFlow()

    private val _avgLatency = MutableStateFlow(0.0)
    val avgLatency: StateFlow<Double> = _avgLatency.asStateFlow()

    private val _jankPercentage = MutableStateFlow(0.0)
    val jankPercentage: StateFlow<Double> = _jankPercentage.asStateFlow()

    private val _jankFrameCount = MutableStateFlow(0)
    val jankFrameCount: StateFlow<Int> = _jankFrameCount.asStateFlow()

    // Backpressure management
    private val frameChannel = Channel<FrameResult>(capacity = Channel.UNLIMITED)
    private val latencyHistory = mutableListOf<Double>()
    private val maxHistorySize = 100

    private var processingJob: Job? = null
    private var monitoringJob: Job? = null

    // Log throttling for JankStats
    private var lastJankLogMs: Long = 0L

    init {
        startPerformanceMonitoring()
        observePowerSaveMode()
    }

    /**
     * Starts frame processing with adaptive rate based on power save mode
     */
    fun startProcessing() {
        if (_isProcessing.value) return

        _isProcessing.value = true
        processingJob = scope.launch {
            while (_isProcessing.value) {
                val frameRate = if (_isPowerSaveMode.value) 10 else 20 // Hz
                val frameInterval = 1000L / frameRate

                val effectiveComputeLoad = if (_isPowerSaveMode.value) {
                    maxOf(1, _computeLoad.value - 1)
                } else {
                    _computeLoad.value
                }

                val frameResult = convolutionEngine.processFrame(effectiveComputeLoad)
                frameChannel.trySend(frameResult)

                delay(frameInterval)
            }
        }
    }

    /**
     * Stops frame processing
     */
    fun stopProcessing() {
        _isProcessing.value = false
        processingJob?.cancel()
        processingJob = null
    }

    /**
     * Updates compute load (1-5)
     */
    fun setComputeLoad(load: Int) {
        _computeLoad.value = load.coerceIn(1, 5)
    }

    /**
     * Collects frame results and updates UI state efficiently
     */
    private fun startPerformanceMonitoring() {
        monitoringJob = scope.launch {
            frameChannel.consumeAsFlow()
                .collect { frameResult ->
                    updateLatencyMetrics(frameResult.latencyMs)
                }
        }
    }

    private fun updateLatencyMetrics(latency: Double) {
        _frameLatency.value = latency

        latencyHistory.add(latency)
        if (latencyHistory.size > maxHistorySize) {
            latencyHistory.removeAt(0)
        }

        _avgLatency.value = latencyHistory.average()

        updateJankMetrics()
    }

    private fun updateJankMetrics() {
        val metrics = jankStatsCollector.getCurrentMetrics()
        _jankPercentage.value = metrics.jankPercentage
        _jankFrameCount.value = metrics.jankFrameCount

        // Log a concise line every ~5s so it’s easy to copy a 30s excerpt from Logcat
        val now = System.currentTimeMillis()
        if (now - lastJankLogMs >= 5000) {
            val hz = if (_isPowerSaveMode.value) 10 else 20
            Log.i(
                "Telemetry",
                "jank=${"%.1f".format(metrics.jankPercentage)}% (janky=${metrics.jankFrameCount} / frames=${metrics.totalFrameCount}) " +
                        "load=${_computeLoad.value} hz=$hz avgLatency=${"%.1f".format(_avgLatency.value)}ms"
            )
            lastJankLogMs = now
        }
    }

    private fun observePowerSaveMode() {
        scope.launch {
            val pm = application.getPowerManager()
            while (true) {
                _isPowerSaveMode.value = pm?.isPowerSaveMode == true
                delay(1000)
            }
        }
    }


    fun cleanup() {
        stopProcessing()
        monitoringJob?.cancel()
        frameChannel.close()
        jankStatsCollector.reset()
    }
}
