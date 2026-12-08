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
            isLimiterEnabled,
            true,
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
            isLimiterEnabled,
        ).setPreEqAllChannelsTo(preEq).setPostEqAllChannelsTo(postEq).setLimiterAllChannelsTo(limiter).build()
        DynamicsProcessing(NORMAL_PRIORITY, sessionId, config).also { effect ->
            check(effect.setEnabled(true) == AudioEffect.SUCCESS) { "DynamicsProcessing refused to enable" }
        }
    }.onFailure { Timber.w(it, "DynamicsProcessing unavailable for session %d", sessionId) }.getOrNull()

    fun applyCurve(effect: DynamicsProcessing, bandGainsDb: FloatArray, bassGainDb: Float, trebleGainDb: Float) {
        EqualizerBandSpec.BAND_EDGE_FREQUENCIES_HZ.forEachIndexed { index, cutoffHz ->
            effect.setPreEqBandAllChannelsTo(index, DynamicsProcessing.EqBand(true, cutoffHz, bandGainsDb[index]))
        }
        effect.setPostEqBandAllChannelsTo(
            BASS_SHELF_BAND_INDEX,
            DynamicsProcessing.EqBand(true, EqualizerBandSpec.BASS_SHELF_CUTOFF_HZ, bassGainDb),
        )
        effect.setPostEqBandAllChannelsTo(
            TREBLE_SHELF_BAND_INDEX,
            DynamicsProcessing.EqBand(true, EqualizerBandSpec.SPECTRUM_TOP_HZ, trebleGainDb),
        )
    }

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
