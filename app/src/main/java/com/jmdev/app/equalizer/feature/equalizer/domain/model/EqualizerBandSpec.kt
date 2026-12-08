package com.jmdev.app.equalizer.feature.equalizer.domain.model

import kotlin.math.sqrt

/**
 * The fixed shape of this app's equalizer: a graphic EQ spanning the full audible
 * spectrum, plus two independent tone-control shelves for bass (80 Hz) and treble (16 kHz).
 */
object EqualizerBandSpec {
    val BAND_COUNT get() = CENTER_FREQUENCIES_HZ.size
    const val MIN_GAIN_DB = -10f
    const val MAX_GAIN_DB = 10f
    const val BASS_SHELF_CUTOFF_HZ = 80f
    const val TREBLE_SHELF_CUTOFF_HZ = 16_000f
    const val SPECTRUM_TOP_HZ = 20_000f

    val CENTER_FREQUENCIES_HZ: List<Float> = listOf(
        40f, 60f, 80f, 100f, 120f, 300f, 500f, 800f, 1_000f, 3_000f, 5_000f, 10_000f, 12_000f, 16_000f,
    )

    /**
     * Upper edge frequency of each of the [BAND_COUNT] contiguous bands, computed as the
     * geometric mean between adjacent ISO center frequencies (the standard way to turn a list of
     * octave-spaced centers into contiguous band boundaries), with the last edge capped at
     * [SPECTRUM_TOP_HZ].
     */
    val BAND_EDGE_FREQUENCIES_HZ: List<Float> = CENTER_FREQUENCIES_HZ.indices.map { index ->
        if (index == CENTER_FREQUENCIES_HZ.lastIndex) {
            SPECTRUM_TOP_HZ
        } else {
            sqrt(CENTER_FREQUENCIES_HZ[index] * CENTER_FREQUENCIES_HZ[index + 1])
        }
    }

    fun clampGain(gainDb: Float): Float = gainDb.coerceIn(MIN_GAIN_DB, MAX_GAIN_DB)
}
