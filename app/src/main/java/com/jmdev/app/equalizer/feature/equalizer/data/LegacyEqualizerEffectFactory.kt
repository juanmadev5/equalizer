package com.jmdev.app.equalizer.feature.equalizer.data

import android.media.audiofx.AudioEffect
import android.media.audiofx.Equalizer
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerBandSpec
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerCurve
import timber.log.Timber

/**
 * Builds and updates an [Equalizer] effect for one audio session. The device defines its own
 * number of bands and their center frequencies, so the user's 10 graphic-EQ bands plus the
 * bass/treble shelves are combined into one (frequencyHz, gainDb) curve and resampled onto
 * whatever bands the device actually has, via [EqualizerCurve]. No limiter stage exists on this
 * much older effect type.
 */
internal object LegacyEqualizerEffectFactory {

    fun create(sessionId: Int, bandGainsDb: FloatArray, bassGainDb: Float, trebleGainDb: Float): Equalizer? =
        runCatching {
            Equalizer(NORMAL_PRIORITY, sessionId).also { effect ->
                check(effect.setEnabled(true) == AudioEffect.SUCCESS) { "Equalizer refused to enable" }
                applyCurve(effect, bandGainsDb, bassGainDb, trebleGainDb)
            }
        }.onFailure { Timber.w(it, "Legacy equalizer unavailable for session %d", sessionId) }.getOrNull()

    fun applyCurve(effect: Equalizer, bandGainsDb: FloatArray, bassGainDb: Float, trebleGainDb: Float) {
        val curvePoints = buildCurvePoints(bandGainsDb, bassGainDb, trebleGainDb)
        val levelRangeMillibel = effect.bandLevelRange
        for (deviceBand in 0 until effect.numberOfBands) {
            val deviceBandIndex = deviceBand.toShort()
            val centerFrequencyHz = effect.getCenterFreq(deviceBandIndex) / MILLIHERTZ_PER_HERTZ
            val gainDb = EqualizerCurve.gainAtFrequency(curvePoints, centerFrequencyHz)
            val levelMillibel = (gainDb * MILLIBEL_PER_DECIBEL)
                .toInt()
                .coerceIn(levelRangeMillibel[0].toInt(), levelRangeMillibel[1].toInt())
            effect.setBandLevel(deviceBandIndex, levelMillibel.toShort())
        }
    }

    private fun buildCurvePoints(
        bandGainsDb: FloatArray,
        bassGainDb: Float,
        trebleGainDb: Float,
    ): List<Pair<Float, Float>> =
        EqualizerBandSpec.CENTER_FREQUENCIES_HZ.zip(bandGainsDb.toList()) +
            listOf(
                EqualizerBandSpec.BASS_SHELF_CUTOFF_HZ to bassGainDb,
                // Nudged a hair above the ISO 16 kHz band so the two 16 kHz points (the last
                // graphic-EQ band and the treble shelf) don't collide at the same frequency.
                EqualizerBandSpec.TREBLE_SHELF_CUTOFF_HZ * TREBLE_POINT_NUDGE to trebleGainDb,
            )

    private const val NORMAL_PRIORITY = 0
    private const val MILLIHERTZ_PER_HERTZ = 1_000f
    private const val MILLIBEL_PER_DECIBEL = 100f
    private const val TREBLE_POINT_NUDGE = 1.0001f
}
