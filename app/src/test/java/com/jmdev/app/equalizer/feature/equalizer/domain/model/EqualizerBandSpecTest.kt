package com.jmdev.app.equalizer.feature.equalizer.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EqualizerBandSpecTest {

    @Test
    fun `given a gain above the maximum, when clamping, then it is capped at the maximum`() {
        // Given
        val gainAboveMax = EqualizerBandSpec.MAX_GAIN_DB + 5f

        // When
        val clamped = EqualizerBandSpec.clampGain(gainAboveMax)

        // Then
        assertEquals(EqualizerBandSpec.MAX_GAIN_DB, clamped)
    }

    @Test
    fun `given a gain below the minimum, when clamping, then it is capped at the minimum`() {
        // Given
        val gainBelowMin = EqualizerBandSpec.MIN_GAIN_DB - 5f

        // When
        val clamped = EqualizerBandSpec.clampGain(gainBelowMin)

        // Then
        assertEquals(EqualizerBandSpec.MIN_GAIN_DB, clamped)
    }

    @Test
    fun `given a gain within range, when clamping, then it is left unchanged`() {
        // Given
        val gainWithinRange = 3.5f

        // When
        val clamped = EqualizerBandSpec.clampGain(gainWithinRange)

        // Then
        assertEquals(gainWithinRange, clamped)
    }

    @Test
    fun `given the ISO center frequencies, when computing band edges, then they increase monotonically and end at the spectrum top`() {
        // Given
        val edges = EqualizerBandSpec.BAND_EDGE_FREQUENCIES_HZ

        // When
        val isMonotonicallyIncreasing = edges.zipWithNext().all { (current, next) -> next > current }

        // Then
        assertEquals(EqualizerBandSpec.BAND_COUNT, edges.size)
        assertTrue(isMonotonicallyIncreasing)
        assertEquals(EqualizerBandSpec.SPECTRUM_TOP_HZ, edges.last())
    }
}
