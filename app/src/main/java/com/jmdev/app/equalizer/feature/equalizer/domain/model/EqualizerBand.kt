package com.jmdev.app.equalizer.feature.equalizer.domain.model

data class EqualizerBand(
    val index: Int,
    val centerFrequencyHz: Float,
    val gainDb: Float,
)
