package com.telemetry.lab

import com.telemetry.lab.compute.ConvolutionEngine
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

/**
 * Unit tests for ConvolutionEngine
 */
class ConvolutionEngineTest {

    @Test
    fun testConvolutionEngine() = runBlocking {
        val engine = ConvolutionEngine()
        
        // Test basic convolution operation
        val result = engine.processFrame(passes = 1)
        
        // Verify result structure
        assertTrue("Latency should be positive", result.latencyMs > 0)
        assertTrue("Mean should be finite", result.mean.isFinite())
        assertTrue("StdDev should be finite", result.stdDev.isFinite())
        assertEquals("Passes should match input", 1, result.passes)
    }

    @Test
    fun testMultiplePasses() = runBlocking {
        val engine = ConvolutionEngine()
        
        // Test with multiple passes
        val result = engine.processFrame(passes = 3)
        
        assertTrue("Latency should be positive", result.latencyMs > 0)
        assertTrue("Mean should be finite", result.mean.isFinite())
        assertTrue("StdDev should be finite", result.stdDev.isFinite())
        assertEquals("Passes should match input", 3, result.passes)
    }

    @Test
    fun testPerformanceScaling() = runBlocking {
        val engine = ConvolutionEngine()
        
        // Test that more passes take longer
        val result1 = engine.processFrame(passes = 1)
        val result3 = engine.processFrame(passes = 3)
        
        assertTrue("More passes should take longer", result3.latencyMs > result1.latencyMs)
    }
}
