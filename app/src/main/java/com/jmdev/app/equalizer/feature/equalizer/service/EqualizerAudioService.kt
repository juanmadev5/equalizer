package com.jmdev.app.equalizer.feature.equalizer.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.pm.ServiceInfo
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.jmdev.app.equalizer.R
import com.jmdev.app.equalizer.feature.equalizer.data.EqualizerEngineDataSource
import com.jmdev.app.equalizer.feature.equalizer.domain.EqualizerRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Keeps the process alive at foreground priority for as long as the user wants the equalizer
 * active. [EqualizerEngineDataSource] needs a live process to keep listening for other apps'
 * audio sessions and to hold the resulting [android.media.audiofx.AudioEffect] instances, so this
 * service's only reason to exist is to provide that.
 */
@AndroidEntryPoint
class EqualizerAudioService : LifecycleService() {

    @Inject
    lateinit var engineDataSource: EqualizerEngineDataSource

    @Inject
    lateinit var repository: EqualizerRepository

    override fun onCreate() {
        super.onCreate()
        startForegroundWithNotification()
        lifecycleScope.launch {
            engineDataSource.start(repository.settings.first())
        }
    }

    override fun onDestroy() {
        engineDataSource.stop()
        super.onDestroy()
    }

    // FOREGROUND_SERVICE_TYPE_SPECIAL_USE is a plain int constant, stable since it was added in
    // API 34; ServiceCompat.startForeground is designed to take it on every minSdk and simply
    // ignores it below API 29, so inlining it here is safe despite minSdk being 33.
    @SuppressLint("InlinedApi")
    private fun startForegroundWithNotification() {
        val channel = NotificationChannel(
            NOTIFICATION_CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply { description = getString(R.string.notification_channel_description) }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)

        val notification: Notification = NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_text))
            .setSmallIcon(R.drawable.ic_notification_equalizer)
            .setSilent(true)
            .setOngoing(true)
            .build()

        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
        )
    }

    private companion object {
        const val NOTIFICATION_CHANNEL_ID = "equalizer_global_effect"
        const val NOTIFICATION_ID = 1
    }
}
