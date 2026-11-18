package com.jmdev.app.equalizer.feature.equalizer.data

import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerEngineStatus
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerSettings
import kotlinx.coroutines.flow.StateFlow

/**
 * Wraps the platform's audio effect engine. A single implementation of this talks to
 * android.media.audiofx directly; everything else in the app only sees this interface.
 */
interface EqualizerEngineDataSource {
    val status: StateFlow<EqualizerEngineStatus>

    /** Starts listening for audio sessions to equalize and applies [initialSettings] to them. */
    fun start(initialSettings: EqualizerSettings)

    fun stop()
    fun applyBandGain(bandIndex: Int, gainDb: Float)
    fun applyBassGain(gainDb: Float)
    fun applyTrebleGain(gainDb: Float)
    fun applyLimiterEnabled(enabled: Boolean)
}
