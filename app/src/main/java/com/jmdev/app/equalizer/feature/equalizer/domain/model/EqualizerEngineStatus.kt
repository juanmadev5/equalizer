package com.jmdev.app.equalizer.feature.equalizer.domain.model

/**
 * Live state of the system-wide audio effect, as opposed to the user's persisted preference
 * to have it enabled.
 */
enum class EqualizerEngineStatus {
    DISABLED,
    ENABLED,
    UNAVAILABLE,
}
