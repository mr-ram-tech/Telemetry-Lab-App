package com.telemetry.lab.ui

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.telemetry.lab.service.TelemetryForegroundService
import com.telemetry.lab.telemetry.TelemetryManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * ViewModel for Telemetry Lab UI
 * Manages service binding and exposes telemetry data to Compose UI
 */
class TelemetryViewModel(application: Application) : AndroidViewModel(application) {
    
    private var telemetryManager: TelemetryManager? = null
    private var isServiceBound = false
    
    // UI State
    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()
    
    private val _computeLoad = MutableStateFlow(2)
    val computeLoad: StateFlow<Int> = _computeLoad.asStateFlow()
    
    private val _frameLatency = MutableStateFlow(0.0)
    val frameLatency: StateFlow<Double> = _frameLatency.asStateFlow()
    
    private val _avgLatency = MutableStateFlow(0.0)
    val avgLatency: StateFlow<Double> = _avgLatency.asStateFlow()
    
    private val _jankPercentage = MutableStateFlow(0.0)
    val jankPercentage: StateFlow<Double> = _jankPercentage.asStateFlow()
    
    private val _jankFrameCount = MutableStateFlow(0)
    val jankFrameCount: StateFlow<Int> = _jankFrameCount.asStateFlow()
    
    private val _isPowerSaveMode = MutableStateFlow(false)
    val isPowerSaveMode: StateFlow<Boolean> = _isPowerSaveMode.asStateFlow()
    
    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as TelemetryForegroundService.TelemetryBinder
            telemetryManager = binder.getTelemetryManager()
            isServiceBound = true
            
            // Observe telemetry manager state
            observeTelemetryState()
        }
        
        override fun onServiceDisconnected(name: ComponentName?) {
            telemetryManager = null
            isServiceBound = false
        }
    }
    
    init {
        bindToService()
    }
    
    private fun bindToService() {
        val intent = Intent(getApplication(), TelemetryForegroundService::class.java)
        getApplication<Application>().bindService(
            intent,
            serviceConnection,
            Context.BIND_AUTO_CREATE
        )
    }
    
    private fun observeTelemetryState() {
        telemetryManager?.let { manager ->
            viewModelScope.launch {
                // Collect all state from telemetry manager
                launch {
                    manager.isProcessing.collect { _isProcessing.value = it }
                }
                launch {
                    manager.computeLoad.collect { _computeLoad.value = it }
                }
                launch {
                    manager.frameLatency.collect { _frameLatency.value = it }
                }
                launch {
                    manager.avgLatency.collect { _avgLatency.value = it }
                }
                launch {
                    manager.jankPercentage.collect { _jankPercentage.value = it }
                }
                launch {
                    manager.jankFrameCount.collect { _jankFrameCount.value = it }
                }
                launch {
                    manager.isPowerSaveMode.collect { _isPowerSaveMode.value = it }
                }
            }
        }
    }
    
    fun startProcessing() {
        if (!isServiceBound) {
            // Start service if not bound
            TelemetryForegroundService.startService(getApplication())
            bindToService()
        }
        telemetryManager?.startProcessing()
    }
    
    fun stopProcessing() {
        telemetryManager?.stopProcessing()
    }
    
    fun setComputeLoad(load: Int) {
        telemetryManager?.setComputeLoad(load)
    }
    
    override fun onCleared() {
        super.onCleared()
        if (isServiceBound) {
            getApplication<Application>().unbindService(serviceConnection)
        }
    }
}
