package com.jmdev.app.equalizer.feature.equalizer.data

import com.jmdev.app.equalizer.feature.equalizer.domain.EqualizerRepository
import com.jmdev.app.equalizer.feature.equalizer.domain.EqualizerServiceController
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerBandSpec
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerEngineStatus
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EqualizerRepositoryImpl @Inject constructor(
    private val preferencesDataSource: EqualizerPreferencesDataSource,
    private val engineDataSource: EqualizerEngineDataSource,
    private val serviceController: EqualizerServiceController,
) : EqualizerRepository {

    override val settings: Flow<EqualizerSettings> = preferencesDataSource.settings
    override val engineStatus: Flow<EqualizerEngineStatus> = engineDataSource.status

    override suspend fun setEnabled(enabled: Boolean) {
        preferencesDataSource.setEnabled(enabled)
        if (enabled) serviceController.start() else serviceController.stop()
    }

    override suspend fun setBandGain(bandIndex: Int, gainDb: Float) {
        val clamped = EqualizerBandSpec.clampGain(gainDb)
        preferencesDataSource.setBandGain(bandIndex, clamped)
        previewBandGain(bandIndex, clamped)
    }

    override suspend fun setBassGain(gainDb: Float) {
        val clamped = EqualizerBandSpec.clampGain(gainDb)
        preferencesDataSource.setBassGain(clamped)
        previewBassGain(clamped)
    }

    override suspend fun setTrebleGain(gainDb: Float) {
        val clamped = EqualizerBandSpec.clampGain(gainDb)
        preferencesDataSource.setTrebleGain(clamped)
        previewTrebleGain(clamped)
    }

    override suspend fun setLimiterEnabled(enabled: Boolean) {
        preferencesDataSource.setLimiterEnabled(enabled)
        if (engineDataSource.status.value == EqualizerEngineStatus.ENABLED) {
            engineDataSource.applyLimiterEnabled(enabled)
        }
    }

    override suspend fun exportPreset(): String = EqualizerPresetJson.encode(settings.first())

    override suspend fun importPreset(json: String) {
        val preset = EqualizerPresetJson.decode(json)
        preferencesDataSource.savePreset(preset)
        if (engineDataSource.status.value == EqualizerEngineStatus.ENABLED) {
            preset.bandGainsDb.forEachIndexed(engineDataSource::applyBandGain)
            engineDataSource.applyBassGain(preset.bassGainDb)
            engineDataSource.applyTrebleGain(preset.trebleGainDb)
            engineDataSource.applyLimiterEnabled(preset.isLimiterEnabled)
        }
    }

    override suspend fun resetAll() {
        preferencesDataSource.resetAll()
        if (engineDataSource.status.value == EqualizerEngineStatus.ENABLED) {
            repeat(EqualizerBandSpec.BAND_COUNT) { index -> engineDataSource.applyBandGain(index, RESET_GAIN_DB) }
            engineDataSource.applyBassGain(RESET_GAIN_DB)
            engineDataSource.applyTrebleGain(RESET_GAIN_DB)
        }
    }

    override fun previewBandGain(bandIndex: Int, gainDb: Float) {
        if (engineDataSource.status.value == EqualizerEngineStatus.ENABLED) {
            engineDataSource.applyBandGain(bandIndex, EqualizerBandSpec.clampGain(gainDb))
        }
    }

    override fun previewBassGain(gainDb: Float) {
        if (engineDataSource.status.value == EqualizerEngineStatus.ENABLED) {
            engineDataSource.applyBassGain(EqualizerBandSpec.clampGain(gainDb))
        }
    }

    override fun previewTrebleGain(gainDb: Float) {
        if (engineDataSource.status.value == EqualizerEngineStatus.ENABLED) {
            engineDataSource.applyTrebleGain(EqualizerBandSpec.clampGain(gainDb))
        }
    }

    private companion object {
        const val RESET_GAIN_DB = 0f
    }
}
