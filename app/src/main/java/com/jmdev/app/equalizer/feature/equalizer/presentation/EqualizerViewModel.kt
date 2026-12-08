package com.jmdev.app.equalizer.feature.equalizer.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jmdev.app.equalizer.feature.equalizer.domain.EqualizerRepository
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerBand
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerBandSpec
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerEngineStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import com.jmdev.app.equalizer.R
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class EqualizerViewModel @Inject constructor(
    private val repository: EqualizerRepository,
) : ViewModel() {

    val uiState: StateFlow<EqualizerUiState> = combine(
        repository.settings,
        repository.engineStatus,
    ) { settings, status ->
        EqualizerUiState(
            isEnabled = settings.isEnabled && status != EqualizerEngineStatus.UNAVAILABLE,
            isGlobalEffectUnavailable = status == EqualizerEngineStatus.UNAVAILABLE,
            bands = EqualizerBandSpec.CENTER_FREQUENCIES_HZ.mapIndexed { index, centerFrequencyHz ->
                EqualizerBand(
                    index = index,
                    centerFrequencyHz = centerFrequencyHz,
                    gainDb = settings.bandGainsDb.getOrElse(index) { 0f },
                )
            },
            bassGainDb = settings.bassGainDb,
            trebleGainDb = settings.trebleGainDb,
            isLimiterEnabled = settings.isLimiterEnabled,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STATE_SUBSCRIPTION_TIMEOUT_MS), EqualizerUiState())

    private val transferResults = Channel<Int>(Channel.BUFFERED)
    val transferMessages = transferResults.receiveAsFlow()

    fun importPreset(read: () -> String) = transfer(R.string.preset_imported, R.string.preset_import_error) {
        repository.importPreset(withContext(Dispatchers.IO) { read() })
    }

    fun exportPreset(write: (String) -> Unit) = transfer(R.string.preset_exported, R.string.preset_export_error) {
        val json = repository.exportPreset()
        withContext(Dispatchers.IO) { write(json) }
    }

    private fun transfer(success: Int, failure: Int, operation: suspend () -> Unit) {
        viewModelScope.launch {
            val message = try {
                operation()
                success
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                Timber.w(exception, "Preset transfer failed")
                failure
            }
            transferResults.send(message)
        }
    }

    fun onToggleEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setEnabled(enabled) }
    }

    fun onBandGainPreview(bandIndex: Int, gainDb: Float) {
        repository.previewBandGain(bandIndex, gainDb)
    }

    fun onBandGainCommitted(bandIndex: Int, gainDb: Float) {
        viewModelScope.launch { repository.setBandGain(bandIndex, gainDb) }
    }

    fun onBassGainPreview(gainDb: Float) {
        repository.previewBassGain(gainDb)
    }

    fun onBassGainCommitted(gainDb: Float) {
        viewModelScope.launch { repository.setBassGain(gainDb) }
    }

    fun onTrebleGainPreview(gainDb: Float) {
        repository.previewTrebleGain(gainDb)
    }

    fun onTrebleGainCommitted(gainDb: Float) {
        viewModelScope.launch { repository.setTrebleGain(gainDb) }
    }

    fun onLimiterToggled(enabled: Boolean) {
        viewModelScope.launch { repository.setLimiterEnabled(enabled) }
    }

    fun onResetAll() {
        viewModelScope.launch { repository.resetAll() }
    }

    private companion object {
        const val STATE_SUBSCRIPTION_TIMEOUT_MS = 5_000L
    }
}
