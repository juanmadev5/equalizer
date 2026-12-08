package com.jmdev.app.equalizer.feature.equalizer.data

import android.media.AudioPlaybackConfiguration
import timber.log.Timber

/**
 * Best-effort fallback for devices that expose real IDs in playback configurations.
 * Android normally anonymizes these configurations for third-party apps.
 */
internal object HiddenPlaybackSessionIdReader {

    private val getSessionIdMethod = runCatching {
        val clazz = AudioPlaybackConfiguration::class.java
        val candidateNames = listOf("getClientAudioSessionId", "getSessionId")
        var method: java.lang.reflect.Method? = null
        for (name in candidateNames) {
            try {
                method = clazz.getMethod(name)
                break
            } catch (e: NoSuchMethodException) { }
        }
        method?.apply { isAccessible = true }
            ?: throw NoSuchMethodException("No session ID method found on AudioPlaybackConfiguration")
    }.onFailure {
        Timber.w(it, "AudioPlaybackConfiguration session ID method is not reachable on this device")
    }.getOrNull()

    fun read(config: AudioPlaybackConfiguration): Int? =
        runCatching { getSessionIdMethod?.invoke(config) as? Int }
            .onFailure { Timber.w(it, "Failed to read the session id of an active playback configuration") }
            .getOrNull()
}