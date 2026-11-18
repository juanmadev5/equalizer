package com.jmdev.app.equalizer.feature.equalizer.presentation

import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerBand

data class EqualizerUiState(
    val isEnabled: Boolean = false,
    val isGlobalEffectUnavailable: Boolean = false,
    val bands: List<EqualizerBand> = emptyList(),
    val bassGainDb: Float = 0f,
    val trebleGainDb: Float = 0f,
    val isLimiterEnabled: Boolean = false,
)
