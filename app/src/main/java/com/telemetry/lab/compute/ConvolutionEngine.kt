package com.telemetry.lab.compute

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.sqrt

/**
 * CPU-intensive convolution engine simulating edge inference pipeline
 * Processes 256x256 float arrays with configurable convolution passes
 */
class ConvolutionEngine {
    
    companion object {
        private const val ARRAY_SIZE = 256
        private const val KERNEL_SIZE = 3
        
        // Fixed 3x3 kernel for convolution
        private val KERNEL = arrayOf(
            floatArrayOf(0.1f, 0.2f, 0.1f),
            floatArrayOf(0.2f, 0.4f, 0.2f),
            floatArrayOf(0.1f, 0.2f, 0.1f)
        )
    }
    
    /**
     * Processes a single frame with N convolution passes
     * @param passes Number of convolution iterations (controlled by compute load slider)
     * @return Frame processing result with timing and statistics
     */
    suspend fun processFrame(passes: Int): FrameResult = withContext(Dispatchers.Default) {
        val startTime = System.nanoTime()
        
        // Initialize 256x256 float array with random data
        var data = generateRandomArray()
        
        // Apply convolution N times
        repeat(passes) {
            data = applyConvolution(data)
        }
        
        val endTime = System.nanoTime()
        val latencyMs = (endTime - startTime) / 1_000_000.0
        
        // Calculate statistics
        val flattened = data.flatMap { it.toList() }
        val mean = flattened.average().toFloat()
        val variance = flattened.map { (it - mean) * (it - mean) }.average().toFloat()
        val stdDev = sqrt(variance.toDouble()).toFloat()
        
        FrameResult(
            latencyMs = latencyMs,
            mean = mean,
            stdDev = stdDev,
            passes = passes
        )
    }
    
    private fun generateRandomArray(): Array<FloatArray> {
        return Array(ARRAY_SIZE) { 
            FloatArray(ARRAY_SIZE) { 
                (Math.random() * 2.0 - 1.0).toFloat() // Range [-1, 1]
            }
        }
    }
    
    private fun applyConvolution(data: Array<FloatArray>): Array<FloatArray> {
        val result = Array(ARRAY_SIZE) { FloatArray(ARRAY_SIZE) }
        
        for (i in 1 until ARRAY_SIZE - 1) {
            for (j in 1 until ARRAY_SIZE - 1) {
                var sum = 0.0f
                
                for (ki in 0 until KERNEL_SIZE) {
                    for (kj in 0 until KERNEL_SIZE) {
                        val row = i + ki - 1
                        val col = j + kj - 1
                        sum += data[row][col] * KERNEL[ki][kj]
                    }
                }
                
                result[i][j] = sum
            }
        }
        
        // Copy borders from original data
        for (i in 0 until ARRAY_SIZE) {
            result[0][i] = data[0][i]
            result[ARRAY_SIZE - 1][i] = data[ARRAY_SIZE - 1][i]
        }
        for (i in 0 until ARRAY_SIZE) {
            result[i][0] = data[i][0]
            result[i][ARRAY_SIZE - 1] = data[i][ARRAY_SIZE - 1]
        }
        
        return result
    }
}

data class FrameResult(
    val latencyMs: Double,
    val mean: Float,
    val stdDev: Float,
    val passes: Int
)
