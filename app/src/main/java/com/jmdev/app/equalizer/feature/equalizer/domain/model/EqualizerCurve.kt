package com.jmdev.app.equalizer.feature.equalizer.domain.model

import kotlin.math.ln

/**
 * Reads a piecewise gain curve defined by (frequencyHz, gainDb) points, interpolating linearly
 * in log-frequency space (the natural scale for octave-spaced audio bands) between the two
 * points that straddle the requested frequency, and clamping to the nearest endpoint gain
 * outside the curve's range.
 */
object EqualizerCurve {
    fun gainAtFrequency(points: List<Pair<Float, Float>>, frequencyHz: Float): Float {
        val sorted = points.sortedBy { it.first }
        val lowest = sorted.first()
        val highest = sorted.last()
        return when {
            frequencyHz <= lowest.first -> lowest.second
            frequencyHz >= highest.first -> highest.second
            else -> interpolateBetweenNeighbours(sorted, frequencyHz)
        }
    }

    private fun interpolateBetweenNeighbours(sortedPoints: List<Pair<Float, Float>>, frequencyHz: Float): Float {
        val upperIndex = sortedPoints.indexOfFirst { it.first >= frequencyHz }
        val (lowerFrequencyHz, lowerGainDb) = sortedPoints[upperIndex - 1]
        val (upperFrequencyHz, upperGainDb) = sortedPoints[upperIndex]
        if (upperFrequencyHz == lowerFrequencyHz) return upperGainDb
        val fraction = (ln(frequencyHz) - ln(lowerFrequencyHz)) / (ln(upperFrequencyHz) - ln(lowerFrequencyHz))
        return lowerGainDb + fraction * (upperGainDb - lowerGainDb)
    }
}
