package com.jmdev.app.equalizer.feature.equalizer.domain

/**
 * Starts/stops the platform component that keeps the global audio effect alive in the
 * background. Abstracted so the ViewModel never depends on Android's Context/Service APIs
 * directly.
 */
interface EqualizerServiceController {
    fun start()
    fun stop()
}
