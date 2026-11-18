package com.jmdev.app.equalizer.core.logging

import timber.log.Timber

/**
 * Logs an uncaught exception before handing off to the previous handler (the system's default
 * crash dialog), so the failure is visible in logs instead of only in the OS crash report.
 */
class CrashLoggingExceptionHandler(
    private val previousHandler: Thread.UncaughtExceptionHandler?,
) : Thread.UncaughtExceptionHandler {
    override fun uncaughtException(thread: Thread, throwable: Throwable) {
        Timber.e(throwable, "Uncaught exception on thread %s", thread.name)
        previousHandler?.uncaughtException(thread, throwable)
    }
}
