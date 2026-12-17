package com.jmdev.app.equalizer.feature.equalizer.data

import android.media.audiofx.AudioEffect
import android.media.audiofx.DynamicsProcessing
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerBandSpec
import timber.log.Timber

/**
 * Builds and updates a [DynamicsProcessing] effect for one audio session: a graphic PreEq stage
 * for the graphic EQ, a 3-band PostEq stage for the independent bass/treble shelves (its middle
 * band is always left at 0 dB and only exists to isolate the two shelves), and an optional
 * Limiter stage as a safety ceiling against clipping when several bands are boosted at once.
 */
internal object DynamicsProcessingEffectFactory {

    fun create(
        sessionId: Int,
        bandGainsDb: FloatArray,
        bassGainDb: Float,
        trebleGainDb: Float,
        isLimiterEnabled: Boolean,
    ): DynamicsProcessing? = runCatching {
        val preEq = DynamicsProcessing.Eq(true, true, EqualizerBandSpec.BAND_COUNT).apply {
            EqualizerBandSpec.BAND_EDGE_FREQUENCIES_HZ.forEachIndexed { index, cutoffHz ->
                setBand(index, DynamicsProcessing.EqBand(true, cutoffHz, bandGainsDb[index]))
            }
        }
        val postEq = DynamicsProcessing.Eq(true, true, POST_EQ_BAND_COUNT).apply {
            setBand(
                BASS_SHELF_BAND_INDEX,
                DynamicsProcessing.EqBand(true, EqualizerBandSpec.BASS_SHELF_CUTOFF_HZ, bassGainDb),
            )
            setBand(
                NEUTRAL_MID_BAND_INDEX,
                DynamicsProcessing.EqBand(true, EqualizerBandSpec.TREBLE_SHELF_CUTOFF_HZ, NEUTRAL_GAIN_DB),
            )
            setBand(
                TREBLE_SHELF_BAND_INDEX,
                DynamicsProcessing.EqBand(true, EqualizerBandSpec.SPECTRUM_TOP_HZ, trebleGainDb),
            )
        }
        val limiter = DynamicsProcessing.Limiter(
            true,
            isLimiterEnabled,
            LIMITER_LINK_GROUP,
            LIMITER_ATTACK_TIME_MS,
            LIMITER_RELEASE_TIME_MS,
            LIMITER_RATIO,
            LIMITER_THRESHOLD_DB,
            LIMITER_POST_GAIN_DB,
        )
        val config = DynamicsProcessing.Config.Builder(
            DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
            CHANNEL_COUNT,
            true,
            EqualizerBandSpec.BAND_COUNT,
            false,
            NO_MBC_BANDS,
            true,
            POST_EQ_BAND_COUNT,
            true,
        ).setPreferredFrameDuration(PREFERRED_FRAME_MS)
            .setPreEqAllChannelsTo(preEq)
            .setPostEqAllChannelsTo(postEq)
            .setLimiterAllChannelsTo(limiter)
            .build()
        DynamicsProcessing(NORMAL_PRIORITY, sessionId, config).also { effect ->
            effect.setInputGainAllChannelsTo(-headroom(bandGainsDb, bassGainDb, trebleGainDb))
            check(effect.setEnabled(true) == AudioEffect.SUCCESS) { "DynamicsProcessing refused to enable" }
        }
    }.onFailure { Timber.w(it, "DynamicsProcessing unavailable for session %d", sessionId) }.getOrNull()

    fun headroom(bands: FloatArray, bass: Float, treble: Float): Float {
        val edges = EqualizerBandSpec.BAND_EDGE_FREQUENCIES_HZ
        var peak = 0f
        for (index in bands.indices) {
            val low = if (index == 0) 0f else edges[index - 1]
            val high = edges[index]
            val gain = bands[index]
            if (low < EqualizerBandSpec.BASS_SHELF_CUTOFF_HZ) peak = maxOf(peak, gain + bass)
            if (high > EqualizerBandSpec.TREBLE_SHELF_CUTOFF_HZ) peak = maxOf(peak, gain + treble)
            if (high > EqualizerBandSpec.BASS_SHELF_CUTOFF_HZ && low < EqualizerBandSpec.TREBLE_SHELF_CUTOFF_HZ) {
                peak = maxOf(peak, gain)
            }
        }
        return (peak - COMPENSATION_THRESHOLD_DB).coerceAtLeast(0f)
    }

    fun applyChanges(
        effect: DynamicsProcessing,
        previous: FloatArray,
        bands: FloatArray,
        oldBass: Float,
        bass: Float,
        oldTreble: Float,
        treble: Float,
    ) {
        val oldHeadroom = headroom(previous, oldBass, oldTreble)
        val newHeadroom = headroom(bands, bass, treble)
        if (newHeadroom > oldHeadroom) effect.setInputGainAllChannelsTo(-newHeadroom)
        bands.forEachIndexed { index, gain ->
            if (gain != previous[index]) {
                val cutoff = EqualizerBandSpec.BAND_EDGE_FREQUENCIES_HZ[index]
                effect.setPreEqBandAllChannelsTo(index, DynamicsProcessing.EqBand(true, cutoff, gain))
            }
        }
        if (oldBass != bass) effect.setPostEqBandAllChannelsTo(
            BASS_SHELF_BAND_INDEX, DynamicsProcessing.EqBand(true, EqualizerBandSpec.BASS_SHELF_CUTOFF_HZ, bass),
        )
        if (oldTreble != treble) effect.setPostEqBandAllChannelsTo(
            TREBLE_SHELF_BAND_INDEX, DynamicsProcessing.EqBand(true, EqualizerBandSpec.SPECTRUM_TOP_HZ, treble),
        )
        if (newHeadroom < oldHeadroom) effect.setInputGainAllChannelsTo(-newHeadroom)
    }

    private const val COMPENSATION_THRESHOLD_DB = 8f
    private const val PREFERRED_FRAME_MS = 20f
    private const val NORMAL_PRIORITY = 0
    private const val CHANNEL_COUNT = 2
    private const val NO_MBC_BANDS = 0
    private const val POST_EQ_BAND_COUNT = 3
    private const val BASS_SHELF_BAND_INDEX = 0
    private const val NEUTRAL_MID_BAND_INDEX = 1
    private const val TREBLE_SHELF_BAND_INDEX = 2
    private const val NEUTRAL_GAIN_DB = 0f

    // A fast, mostly-transparent safety ceiling: it only engages when boosted bands push the
    // signal close to 0 dBFS, instead of coloring the sound like a music compressor would.
    private const val LIMITER_LINK_GROUP = 0
    private const val LIMITER_ATTACK_TIME_MS = 3f
    private const val LIMITER_RELEASE_TIME_MS = 60f
    private const val LIMITER_RATIO = 20f
    private const val LIMITER_THRESHOLD_DB = -1f
    private const val LIMITER_POST_GAIN_DB = 0f
}
