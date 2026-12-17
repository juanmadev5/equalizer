package com.jmdev.app.equalizer.feature.equalizer.data

import android.media.audiofx.AudioEffect
import android.media.audiofx.Equalizer
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerBandSpec
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerCurve
import timber.log.Timber

/**
 * Builds and updates an [Equalizer] effect for one audio session. The device defines its own
 * number of bands and their center frequencies, so the user's graphic-EQ bands are resampled onto the device bands
 * via [EqualizerCurve]. The tone controls are then applied at each device band center.
 * No limiter stage exists on this
 * much older effect type.
 */
internal object LegacyEqualizerEffectFactory {

    fun create(sessionId: Int, bandGainsDb: FloatArray, bassGainDb: Float, trebleGainDb: Float): Equalizer? =
        runCatching {
            Equalizer(NORMAL_PRIORITY, sessionId).also { effect ->
                applyCurve(effect, bandGainsDb, bassGainDb, trebleGainDb)
                check(effect.setEnabled(true) == AudioEffect.SUCCESS) { "Equalizer refused to enable" }
            }
        }.onFailure { Timber.w(it, "Legacy equalizer unavailable for session %d", sessionId) }.getOrNull()

    fun applyCurve(effect: Equalizer, bandGainsDb: FloatArray, bassGainDb: Float, trebleGainDb: Float) {
        val curvePoints = EqualizerBandSpec.CENTER_FREQUENCIES_HZ.zip(bandGainsDb.asList())
        val headroom = DynamicsProcessingEffectFactory.headroom(bandGainsDb, bassGainDb, trebleGainDb)
        val levelRangeMillibel = effect.bandLevelRange
        for (deviceBand in 0 until effect.numberOfBands) {
            val deviceBandIndex = deviceBand.toShort()
            val centerFrequencyHz = effect.getCenterFreq(deviceBandIndex) / MILLIHERTZ_PER_HERTZ
            val toneGain = when {
                centerFrequencyHz <= EqualizerBandSpec.BASS_SHELF_CUTOFF_HZ -> bassGainDb
                centerFrequencyHz >= EqualizerBandSpec.TREBLE_SHELF_CUTOFF_HZ -> trebleGainDb
                else -> 0f
            }
            val gainDb = EqualizerCurve.gainAtFrequency(curvePoints, centerFrequencyHz) + toneGain - headroom
            val levelMillibel = (gainDb * MILLIBEL_PER_DECIBEL)
                .toInt()
                .coerceIn(levelRangeMillibel[0].toInt(), levelRangeMillibel[1].toInt())
            if (effect.getBandLevel(deviceBandIndex) != levelMillibel.toShort()) {
                effect.setBandLevel(deviceBandIndex, levelMillibel.toShort())
            }
        }
    }

    private const val NORMAL_PRIORITY = 0
    private const val MILLIHERTZ_PER_HERTZ = 1_000f
    private const val MILLIBEL_PER_DECIBEL = 100f
}
