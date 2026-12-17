package com.jmdev.app.equalizer.feature.equalizer.data

import android.content.Context
import android.media.AudioManager
import androidx.test.platform.app.InstrumentationRegistry
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerBandSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DynamicsProcessingEffectTest {
    @Test
    fun stackedBoostsAreCompensatedBeforeTheLimiter() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val flat = FloatArray(EqualizerBandSpec.BAND_COUNT)
        val effect = requireNotNull(DynamicsProcessingEffectFactory.create(audio.generateAudioSessionId(), flat, 0f, 0f, true))
        try {
            assertEquals(20f, effect.config.preferredFrameDuration, 0.01f)
            val mids = flat.copyOf().apply { this[6] = 8f }
            DynamicsProcessingEffectFactory.applyChanges(effect, flat, mids, 0f, 6f, 0f, 0f)
            assertEquals(0f, effect.getInputGainByChannelIndex(0), 0.01f)
            val boosted = flat.copyOf().apply { this[0] = 10f }
            DynamicsProcessingEffectFactory.applyChanges(effect, mids, boosted, 6f, 10f, 0f, 0f)
            assertEquals(-12f, effect.getInputGainByChannelIndex(0), 0.01f)
            assertEquals(10f, effect.getPreEqBandByChannelIndex(0, 0).gain, 0.01f)
            assertTrue(effect.getLimiterByChannelIndex(0).isEnabled)
            DynamicsProcessingEffectFactory.applyChanges(effect, boosted, flat, 10f, 0f, 0f, 0f)
            assertEquals(0f, effect.getInputGainByChannelIndex(0), 0.01f)
        } finally {
            effect.release()
        }
    }
}
