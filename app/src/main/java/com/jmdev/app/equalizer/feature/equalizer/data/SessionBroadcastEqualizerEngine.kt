package com.jmdev.app.equalizer.feature.equalizer.data

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.os.Handler
import android.os.SystemClock
import android.os.Looper
import android.media.audiofx.AudioEffect
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import androidx.core.content.ContextCompat
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerBandSpec
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerEngineStatus
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.exp

/**
 * Uses player broadcasts and, when DUMP access is granted, checks running media sessions as
 * soon as the equalizer starts. Public playback callbacks tell us when to refresh the snapshot.
 */
@Singleton
class SessionBroadcastEqualizerEngine @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : EqualizerEngineDataSource {

    private val activeEffectsBySession = mutableMapOf<Int, AudioEffect>()
    private val idleSessions = mutableSetOf<Int>()
    private val broadcastSessions = mutableSetOf<Int>()
    private var sessionScan: Job? = null
    private var receiver: BroadcastReceiver? = null
    private var playbackCallback: AudioManager.AudioPlaybackCallback? = null
    private val bandGainsDb = FloatArray(EqualizerBandSpec.BAND_COUNT)
    private var bassGainDb = 0f
    private var trebleGainDb = 0f
    private val targetBands = FloatArray(EqualizerBandSpec.BAND_COUNT)
    private var targetBass = 0f
    private var targetTreble = 0f
    private val handler = Handler(Looper.getMainLooper())
    private val attachOutputMix = Runnable {
        if (activeEffectsBySession.keys.none { it > 0 } && idleSessions.none { it > 0 }) attachToSession(OUTPUT_MIX)
    }
    private val gainUpdate = Runnable { advanceGains() }
    private var lastGainUpdateMs = 0L
    private var updatePending = false
    private var isLimiterEnabled = false
    private val _status = MutableStateFlow(EqualizerEngineStatus.DISABLED)
    override val status: StateFlow<EqualizerEngineStatus> = _status.asStateFlow()

    override fun start(initialSettings: EqualizerSettings) {
        if (_status.value == EqualizerEngineStatus.ENABLED) {
            Timber.w("Equalizer engine is already running")
            return
        }

        stop()

        bandGainsDb.fill(0f)
        bassGainDb = 0f
        trebleGainDb = 0f
        initialSettings.bandGainsDb.forEachIndexed { index, gain -> targetBands[index] = gain }
        targetBass = initialSettings.bassGainDb
        targetTreble = initialSettings.trebleGainDb
        isLimiterEnabled = initialSettings.isLimiterEnabled

        val canReadAudioDump = context.checkSelfPermission(Manifest.permission.DUMP) ==
            PackageManager.PERMISSION_GRANTED
        val scanRequests = Channel<Unit>(Channel.CONFLATED)
        if (canReadAudioDump) {
            sessionScan = CoroutineScope(Dispatchers.Main).launch {
                scanRequests.receiveAsFlow().collectLatest {
                    val sessions = withContext(Dispatchers.IO) { AudioDumpSessionReader.read() }
                        ?: return@collectLatest
                    ((activeEffectsBySession.keys + idleSessions) - OUTPUT_MIX - broadcastSessions - sessions).forEach(::detachFromSession)
                    sessions.forEach(::attachToSession)
                    updateOutputMix(context.getSystemService(AudioManager::class.java).activePlaybackConfigurations)
                }
            }
        }

        val sessionReceiver = object : BroadcastReceiver() {
            override fun onReceive(receivedContext: Context, intent: Intent) {
                val sessionId = intent.getIntExtra(AudioEffect.EXTRA_AUDIO_SESSION, NO_SESSION)
                val packageName = intent.getStringExtra(AudioEffect.EXTRA_PACKAGE_NAME)
                Timber.i("Received %s for session %d from %s", intent.action, sessionId, packageName)
                if (sessionId <= 0) return
                when (intent.action) {
                    AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION -> {
                        broadcastSessions.add(sessionId)
                        attachToSession(sessionId)
                    }
                    AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION -> {
                        broadcastSessions.remove(sessionId)
                        detachFromSession(sessionId)
                        if (canReadAudioDump) scanRequests.trySend(Unit)
                    }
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
                if (playbackCallback !== this) return
                if (canReadAudioDump) {
                    scanRequests.trySend(Unit)
                } else {
                    attachToAlreadyActiveSessions(configs)
                }
            }
        }
        audioManager.registerAudioPlaybackCallback(callback, Handler(Looper.getMainLooper()))
        playbackCallback = callback

        if (canReadAudioDump) {
            scanRequests.trySend(Unit)
        } else {
            attachToAlreadyActiveSessions(audioManager.activePlaybackConfigurations)
        }

        _status.value = EqualizerEngineStatus.ENABLED
        Timber.i("Equalizer session listener registered successfully")
    }

    override fun stop() {
        lastGainUpdateMs = 0L
        handler.removeCallbacks(attachOutputMix)
        handler.removeCallbacks(gainUpdate)
        updatePending = false
        sessionScan?.cancel()
        sessionScan = null
        idleSessions.clear()
        broadcastSessions.clear()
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
        updateOutputMix(configs)
    }

    private fun updateOutputMix(configs: List<AudioPlaybackConfiguration>) {
        val mediaPlaying = configs.any { it.audioAttributes.usage == AudioAttributes.USAGE_MEDIA }
        if (mediaPlaying && activeEffectsBySession.keys.none { it > 0 } && idleSessions.none { it > 0 }) {
            if (OUTPUT_MIX !in activeEffectsBySession && OUTPUT_MIX !in idleSessions && !handler.hasCallbacks(attachOutputMix)) {
                handler.postDelayed(attachOutputMix, OUTPUT_MIX_GRACE_MS)
            }
        } else {
            handler.removeCallbacks(attachOutputMix)
            if (OUTPUT_MIX in activeEffectsBySession || OUTPUT_MIX in idleSessions) detachFromSession(OUTPUT_MIX)
        }
    }

    override fun applyBandGain(bandIndex: Int, gainDb: Float) {
        targetBands[bandIndex] = gainDb
        scheduleGainUpdate()
    }

    override fun applyBassGain(gainDb: Float) {
        targetBass = gainDb
        scheduleGainUpdate()
    }

    override fun applyTrebleGain(gainDb: Float) {
        targetTreble = gainDb
        scheduleGainUpdate()
    }

    override fun applyLimiterEnabled(enabled: Boolean) {
        if (isLimiterEnabled == enabled) return
        isLimiterEnabled = enabled
        if (enabled) idleSessions.toList().forEach(::attachToSession)
        activeEffectsBySession.values.filterIsInstance<DynamicsProcessing>().forEach { effect ->
            val limiter = effect.getLimiterByChannelIndex(0)
            limiter.isEnabled = enabled
            effect.setLimiterAllChannelsTo(limiter)
        }
    }

    private fun attachToSession(sessionId: Int) {
        if (activeEffectsBySession.containsKey(sessionId)) {
            Timber.d("Session %d already has an effect attached", sessionId)
            return
        }
        if (sessionId > 0) idleSessions.remove(OUTPUT_MIX)
        if (!isLimiterEnabled && targetBass == 0f && targetTreble == 0f && targetBands.all { it == 0f }) {
            idleSessions.add(sessionId)
            return
        }
        idleSessions.remove(sessionId)
        if (activeEffectsBySession.isEmpty()) {
            bandGainsDb.fill(0f)
            bassGainDb = 0f
            trebleGainDb = 0f
        }
        val effect = DynamicsProcessingEffectFactory.create(
            sessionId, bandGainsDb, bassGainDb, trebleGainDb, isLimiterEnabled,
        ) ?: LegacyEqualizerEffectFactory.create(sessionId, bandGainsDb, bassGainDb, trebleGainDb)
        if (effect == null) {
            Timber.w("No equalizer effect could attach to audio session %d", sessionId)
            return
        }
        if (sessionId > 0 && OUTPUT_MIX in activeEffectsBySession) detachFromSession(OUTPUT_MIX)
        Timber.i("Attached %s to session %d", effect.javaClass.simpleName, sessionId)
        activeEffectsBySession[sessionId] = effect
        scheduleGainUpdate()
    }

    private fun detachFromSession(sessionId: Int) {
        idleSessions.remove(sessionId)
        val removed = activeEffectsBySession.remove(sessionId)
        removed?.release()
        Timber.i("Detached session %d (had an effect: %b)", sessionId, removed != null)
    }

    private fun scheduleGainUpdate() {
        if (!updatePending) {
            if (lastGainUpdateMs == 0L) lastGainUpdateMs = SystemClock.uptimeMillis()
            updatePending = true
            handler.postDelayed(gainUpdate, UPDATE_INTERVAL_MS)
        }
    }

    private fun advanceGains() {
        updatePending = false
        idleSessions.toList().forEach(::attachToSession)
        if (activeEffectsBySession.isEmpty()) {
            lastGainUpdateMs = 0L
            return
        }
        val now = SystemClock.uptimeMillis()
        val elapsed = (now - lastGainUpdateMs).coerceIn(1L, UPDATE_INTERVAL_MS * 2)
        val weight = 1f - exp(-elapsed / SMOOTHING_TIME_MS)
        lastGainUpdateMs = now
        val oldBands = bandGainsDb.copyOf()
        val oldBass = bassGainDb
        val oldTreble = trebleGainDb
        bandGainsDb.indices.forEach { bandGainsDb[it] = stepToward(oldBands[it], targetBands[it], weight) }
        bassGainDb = stepToward(oldBass, targetBass, weight)
        trebleGainDb = stepToward(oldTreble, targetTreble, weight)
        if (oldBands.contentEquals(bandGainsDb) && oldBass == bassGainDb && oldTreble == trebleGainDb) {
            lastGainUpdateMs = 0L
            return
        }
        activeEffectsBySession.values.forEach { effect ->
            when (effect) {
                is DynamicsProcessing -> DynamicsProcessingEffectFactory.applyChanges(
                    effect, oldBands, bandGainsDb, oldBass, bassGainDb, oldTreble, trebleGainDb,
                )
                is Equalizer -> LegacyEqualizerEffectFactory.applyCurve(effect, bandGainsDb, bassGainDb, trebleGainDb)
            }
        }
        if (!targetBands.contentEquals(bandGainsDb) || targetBass != bassGainDb || targetTreble != trebleGainDb) {
            scheduleGainUpdate()
        } else {
            lastGainUpdateMs = 0L
        }
    }

    private fun stepToward(current: Float, target: Float, weight: Float): Float {
        val delta = target - current
        return if (abs(delta) <= 0.01f) target else current + delta * weight
    }

    private companion object {
        const val UPDATE_INTERVAL_MS = 16L
        const val SMOOTHING_TIME_MS = 24f
        const val OUTPUT_MIX_GRACE_MS = 120L
        const val OUTPUT_MIX = 0
        const val NO_SESSION = -1
    }
}
