package com.jmdev.app.equalizer.feature.equalizer.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AudioDumpSessionReaderTest {

    @Test
    fun returnsDistinctPositiveSessionsForStartedMediaPlayers() {
        val dump = """
            PlaybackActivityMonitor dump time: 12:00:00
             players:
             AudioPlaybackConfiguration piid:1 state:started attr:AudioAttributes: usage=USAGE_MEDIA sessionId:42
             AudioPlaybackConfiguration piid:2 state:started attr:AudioAttributes: usage=USAGE_GAME sessionId:42
             AudioPlaybackConfiguration piid:3 state:started attr:AudioAttributes: usage=USAGE_MEDIA sessionId:51
             AudioPlaybackConfiguration piid:4 state:paused attr:AudioAttributes: usage=USAGE_MEDIA sessionId:63
             AudioPlaybackConfiguration piid:5 state:started attr:AudioAttributes: usage=USAGE_ALARM sessionId:72
             AudioPlaybackConfiguration piid:6 state:started attr:AudioAttributes: usage=USAGE_MEDIA sessionId:0

             ducked players piids:
             AudioPlaybackConfiguration piid:7 state:started attr:AudioAttributes: usage=USAGE_MEDIA sessionId:89
        """.trimIndent()

        assertEquals(setOf(42, 51), AudioDumpSessionReader.parse(dump.lineSequence()))
    }

    @Test
    fun distinguishesAnEmptyPlayerListFromAnUnavailableDump() {
        assertEquals(emptySet<Int>(), AudioDumpSessionReader.parse(sequenceOf(" players:", "", " ducked players piids:")))
        assertNull(AudioDumpSessionReader.parse(sequenceOf("Permission Denial: can't dump AudioService")))
    }
}
