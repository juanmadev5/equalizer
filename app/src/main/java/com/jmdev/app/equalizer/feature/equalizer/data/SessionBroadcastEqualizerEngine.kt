package com.jmdev.app.equalizer.feature.equalizer.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.media.audiofx.AudioEffect
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import androidx.core.content.ContextCompat
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerBandSpec
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerEngineStatus
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Many devices' audio policy refuses to let a third-party app insert an effect into the global
 * output mix (audio session 0), making that classic approach unreliable. This engine instead
 * discovers each player's own *real* audio session through the
 * [AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION] broadcast that well-behaved media apps
 * (Spotify, YouTube, and others) send when they start playback. That broadcast only covers
 * sessions opened *after* the listener registers, so this also polls
 * [AudioManager.getActivePlaybackConfigurations] (once immediately, then on every
 * [AudioManager.AudioPlaybackCallback] update) and reads each session's id via
 * [HiddenPlaybackSessionIdReader], to catch whatever was already playing. Either way, the
 * equalizer attaches directly to that real session, via [DynamicsProcessingEffectFactory] first
 * and [LegacyEqualizerEffectFactory] as the fallback.
 */
@Singleton
class SessionBroadcastEqualizerEngine @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : EqualizerEngineDataSource {

    private val activeEffectsBySession = mutableMapOf<Int, AudioEffect>()
    private var receiver: BroadcastReceiver? = null
    private var playbackCallback: AudioManager.AudioPlaybackCallback? = null
    private val bandGainsDb = FloatArray(EqualizerBandSpec.BAND_COUNT)
    private var bassGainDb = 0f
    private var trebleGainDb = 0f
    private var isLimiterEnabled = false
    private val _status = MutableStateFlow(EqualizerEngineStatus.DISABLED)
    override val status: StateFlow<EqualizerEngineStatus> = _status.asStateFlow()

    override fun start(initialSettings: EqualizerSettings) {
        if (_status.value == EqualizerEngineStatus.ENABLED) {
            Timber.w("Equalizer engine is already running")
            return
        }

        stop()

        initialSettings.bandGainsDb.forEachIndexed { index, gainDb -> bandGainsDb[index] = gainDb }
        bassGainDb = initialSettings.bassGainDb
        trebleGainDb = initialSettings.trebleGainDb
        isLimiterEnabled = initialSettings.isLimiterEnabled

        val sessionReceiver = object : BroadcastReceiver() {
            override fun onReceive(receivedContext: Context, intent: Intent) {
                val sessionId = intent.getIntExtra(AudioEffect.EXTRA_AUDIO_SESSION, NO_SESSION)
                val packageName = intent.getStringExtra(AudioEffect.EXTRA_PACKAGE_NAME)
                Timber.i("Received %s for session %d from %s", intent.action, sessionId, packageName)
                if (sessionId == NO_SESSION) return
                when (intent.action) {
                    AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION -> attachToSession(sessionId)
                    AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION -> detachFromSession(sessionId)
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION)
            addAction(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION)
        }
        ContextCompat.registerReceiver(context, sessionReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
        receiver = sessionReceiver

        val audioManager = context.getSystemService(AudioManager::class.java)
        val callback = object : AudioManager.AudioPlaybackCallback() {
            override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>) {
                attachToAlreadyActiveSessions(configs)
            }
        }
        audioManager.registerAudioPlaybackCallback(callback, null)
        playbackCallback = callback

        val activeConfigs = audioManager.activePlaybackConfigurations
        Timber.d("Sondeando sesiones activas al iniciar: %d encontradas", activeConfigs.size)
        attachToAlreadyActiveSessions(activeConfigs)

        _status.value = EqualizerEngineStatus.ENABLED
        Timber.i("Equalizer session listener registered successfully")
    }

    override fun stop() {
        receiver?.let(context::unregisterReceiver)
        receiver = null
        playbackCallback?.let {
            context.getSystemService(AudioManager::class.java).unregisterAudioPlaybackCallback(it)
        }
        playbackCallback = null
        activeEffectsBySession.values.forEach { it.release() }
        activeEffectsBySession.clear()
        _status.value = EqualizerEngineStatus.DISABLED
    }

    private fun attachToAlreadyActiveSessions(configs: List<AudioPlaybackConfiguration>) {
        configs.mapNotNull(HiddenPlaybackSessionIdReader::read).filter { it > 0 }.forEach(::attachToSession)
    }

    override fun applyBandGain(bandIndex: Int, gainDb: Float) {
        bandGainsDb[bandIndex] = gainDb
        reapplyToAllSessions()
    }

    override fun applyBassGain(gainDb: Float) {
        bassGainDb = gainDb
        reapplyToAllSessions()
    }

    override fun applyTrebleGain(gainDb: Float) {
        trebleGainDb = gainDb
        reapplyToAllSessions()
    }

    override fun applyLimiterEnabled(enabled: Boolean) {
        isLimiterEnabled = enabled
        // The limiter stage's inUse flag, like the EQ band counts, can't change on a running
        // effect, so every DynamicsProcessing-backed session has to be recreated to pick it up.
        activeEffectsBySession.filterValues { it is DynamicsProcessing }.keys.toList().forEach { sessionId ->
            activeEffectsBySession.remove(sessionId)?.release()
            val effect = DynamicsProcessingEffectFactory.create(
                sessionId, bandGainsDb, bassGainDb, trebleGainDb, isLimiterEnabled,
            )
            if (effect != null) activeEffectsBySession[sessionId] = effect
        }
    }

    private fun attachToSession(sessionId: Int) {
        if (activeEffectsBySession.containsKey(sessionId)) {
            Timber.d("Session %d already has an effect attached", sessionId)
            return
        }
        val effect = DynamicsProcessingEffectFactory.create(
            sessionId, bandGainsDb, bassGainDb, trebleGainDb, isLimiterEnabled,
        ) ?: LegacyEqualizerEffectFactory.create(sessionId, bandGainsDb, bassGainDb, trebleGainDb)
        if (effect == null) {
            Timber.w("No equalizer effect could attach to audio session %d", sessionId)
            return
        }
        Timber.i("Attached %s to session %d", effect.javaClass.simpleName, sessionId)
        activeEffectsBySession[sessionId] = effect
    }

    private fun detachFromSession(sessionId: Int) {
        val removed = activeEffectsBySession.remove(sessionId)
        removed?.release()
        Timber.i("Detached session %d (had an effect: %b)", sessionId, removed != null)
    }

    private fun reapplyToAllSessions() {
        Timber.d("Reapplying gains to %d active session(s)", activeEffectsBySession.size)
        activeEffectsBySession.values.forEach(::applyCurveToEffect)
    }

    private fun applyCurveToEffect(effect: AudioEffect) {
        when (effect) {
            is DynamicsProcessing ->
                DynamicsProcessingEffectFactory.applyCurve(effect, bandGainsDb, bassGainDb, trebleGainDb)
            is Equalizer ->
                LegacyEqualizerEffectFactory.applyCurve(effect, bandGainsDb, bassGainDb, trebleGainDb)
        }
    }

    private companion object {
        const val NO_SESSION = -1
    }
}
