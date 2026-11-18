package com.jmdev.app.equalizer.feature.equalizer.data

import android.media.AudioPlaybackConfiguration
import timber.log.Timber

/**
 * [AudioPlaybackConfiguration.getSessionId] is a real method on every Android release since
 * API 26, but it's marked `@SystemApi` and hidden from the public SDK — this is exactly the
 * trick published system-wide equalizer apps (Poweramp Equalizer and others) use to find a
 * player's real audio session without waiting for it to broadcast
 * [android.media.audiofx.AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION], which only
 * covers sessions that start *after* the listener is registered. Reflection is the only way a
 * regular app can reach it; if a future Android version blocks it, this quietly returns null
 * and the caller falls back to the broadcast-only discovery it already has.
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