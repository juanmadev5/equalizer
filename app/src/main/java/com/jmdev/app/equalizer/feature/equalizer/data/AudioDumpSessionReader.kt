package com.jmdev.app.equalizer.feature.equalizer.data

import timber.log.Timber
import java.io.IOException

internal object AudioDumpSessionReader {

    private val sessionField = Regex("""\bsessionId:\s*(\d+)\b""")
    private val startedField = Regex("""\bstate:\s*started\b""")
    private val mediaUsageField = Regex("""\busage=(USAGE_MEDIA|USAGE_GAME|USAGE_UNKNOWN)\b""")

    fun read(): Set<Int>? = try {
        val process = ProcessBuilder("/system/bin/dumpsys", "-t", "2", "audio")
            .redirectErrorStream(true)
            .start()
        try {
            val sessions = process.inputStream.bufferedReader().useLines { lines ->
                val output = lines.iterator()
                val activeSessions = parse(output.asSequence())
                // Drain the pipe so dumpsys can finish writing before waitFor().
                for (ignored in output) {
                    // Only the player list is needed.
                }
                activeSessions
            }
            sessions.takeIf { process.waitFor() == 0 }
        } finally {
            process.destroy()
        }
    } catch (exception: IOException) {
        Timber.w(exception, "Could not read the active audio sessions")
        null
    }

    internal fun parse(lines: Sequence<String>): Set<Int>? {
        val entries = lines.dropWhile { it.trim() != "players:" }.iterator()
        if (!entries.hasNext()) return null
        entries.next()

        return entries.asSequence()
            .map(String::trim)
            .dropWhile(String::isEmpty)
            .takeWhile { it.startsWith("AudioPlaybackConfiguration ") }
            .filter { startedField.containsMatchIn(it) && mediaUsageField.containsMatchIn(it) }
            .mapNotNull { sessionField.find(it)?.groupValues?.get(1)?.toIntOrNull() }
            .filter { it > 0 }
            .toSet()
    }
}
