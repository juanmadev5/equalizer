package com.jmdev.app.equalizer.feature.equalizer.domain.model

/**
 * The user's persisted equalizer preference: whether the global effect should be running, the
 * gain of each of the [EqualizerBandSpec.BAND_COUNT] graphic-EQ bands, and the two independent
 * tone-control shelves.
 */
data class EqualizerSettings(
    val isEnabled: Boolean,
    val bandGainsDb: List<Float>,
    val bassGainDb: Float,
    val trebleGainDb: Float,
    val isLimiterEnabled: Boolean,
) {
    companion object {
        val DEFAULT = EqualizerSettings(
            isEnabled = false,
            bandGainsDb = List(EqualizerBandSpec.BAND_COUNT) { 0f },
            bassGainDb = 0f,
            trebleGainDb = 0f,
            isLimiterEnabled = false,
        )
    }
}
