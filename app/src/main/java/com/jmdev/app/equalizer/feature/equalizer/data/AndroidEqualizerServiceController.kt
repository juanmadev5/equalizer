package com.jmdev.app.equalizer.feature.equalizer.data

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.jmdev.app.equalizer.feature.equalizer.domain.EqualizerServiceController
import com.jmdev.app.equalizer.feature.equalizer.service.EqualizerAudioService
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidEqualizerServiceController @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : EqualizerServiceController {

    override fun start() {
        ContextCompat.startForegroundService(context, Intent(context, EqualizerAudioService::class.java))
    }

    override fun stop() {
        context.stopService(Intent(context, EqualizerAudioService::class.java))
    }
}
