package com.jmdev.app.equalizer.feature.equalizer.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class EqualizerCurveTest {

    @Test
    fun `given a frequency below the lowest point, when reading the curve, then it returns the lowest point's gain`() {
        // Given
        val points = listOf(100f to 2f, 1000f to -4f)

        // When
        val gainDb = EqualizerCurve.gainAtFrequency(points, frequencyHz = 20f)

        // Then
        assertEquals(2f, gainDb)
    }

    @Test
    fun `given a frequency above the highest point, when reading the curve, then it returns the highest point's gain`() {
        // Given
        val points = listOf(100f to 2f, 1000f to -4f)

        // When
        val gainDb = EqualizerCurve.gainAtFrequency(points, frequencyHz = 20_000f)

        // Then
        assertEquals(-4f, gainDb)
    }

    @Test
    fun `given a frequency exactly halfway in log scale between two points, when reading the curve, then it returns their average gain`() {
        // Given
        val points = listOf(100f to 0f, 10_000f to 10f)

        // When
        val gainDb = EqualizerCurve.gainAtFrequency(points, frequencyHz = 1_000f)

        // Then
        assertEquals(5f, gainDb, 0.01f)
    }

    @Test
    fun `given a frequency matching a point exactly, when reading the curve, then it returns that point's gain`() {
        // Given
        val points = listOf(100f to 0f, 1_000f to -6f, 10_000f to 10f)

        // When
        val gainDb = EqualizerCurve.gainAtFrequency(points, frequencyHz = 1_000f)

        // Then
        assertEquals(-6f, gainDb, 0.01f)
    }
}
