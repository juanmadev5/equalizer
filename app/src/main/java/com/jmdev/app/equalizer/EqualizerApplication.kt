package com.jmdev.app.equalizer

import android.app.Application
import com.jmdev.app.equalizer.core.logging.CrashLoggingExceptionHandler
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber

@HiltAndroidApp
class EqualizerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }
        Thread.setDefaultUncaughtExceptionHandler(
            CrashLoggingExceptionHandler(Thread.getDefaultUncaughtExceptionHandler()),
        )
    }
}
