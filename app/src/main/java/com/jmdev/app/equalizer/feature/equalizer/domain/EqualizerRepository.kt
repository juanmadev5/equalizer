package com.jmdev.app.equalizer.feature.equalizer.domain

import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerEngineStatus
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerSettings
import kotlinx.coroutines.flow.Flow

/**
 * Single source of truth for the equalizer's persisted settings and the live state of the
 * underlying system audio effect.
 */
interface EqualizerRepository {
    val settings: Flow<EqualizerSettings>
    val engineStatus: Flow<EqualizerEngineStatus>

    suspend fun setEnabled(enabled: Boolean)
    suspend fun setBandGain(bandIndex: Int, gainDb: Float)
    suspend fun setBassGain(gainDb: Float)
    suspend fun setTrebleGain(gainDb: Float)
    suspend fun setLimiterEnabled(enabled: Boolean)
    suspend fun importPreset(json: String)
    suspend fun exportPreset(): String
    suspend fun resetAll()

    fun previewBandGain(bandIndex: Int, gainDb: Float)
    fun previewBassGain(gainDb: Float)
    fun previewTrebleGain(gainDb: Float)
}
