package com.jmdev.app.equalizer.feature.equalizer.data

import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerSettings
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EqualizerPresetJsonTest {
    @Test
    fun currentPresetRoundTripsAndOlderLayoutsAreRejected() {
        val frequencies = listOf(40, 60, 90, 120, 300, 500, 800, 1000, 3000, 5000, 10000, 16000)
        val settings = EqualizerSettings.DEFAULT.copy(
            bandGainsDb = frequencies.indices.map { it - 5.5f },
            bassGainDb = 3.5f,
            trebleGainDb = -2.5f,
            isLimiterEnabled = true,
        )
        val exported = EqualizerPresetJson.encode(settings)
        val json = JSONObject(exported)
        val centers = json.getJSONArray("frequenciesHz")
        assertEquals(frequencies, List(centers.length()) { centers.getInt(it) })
        assertEquals(settings, EqualizerPresetJson.decode(exported))

        json.put("version", 2)
        assertTrue(runCatching { EqualizerPresetJson.decode(json.toString()) }.exceptionOrNull() is IllegalArgumentException)
        json.put("version", 3)
        json.put("frequenciesHz", JSONArray(frequencies).put(2, 80))
        assertTrue(runCatching { EqualizerPresetJson.decode(json.toString()) }.exceptionOrNull() is IllegalArgumentException)
    }
}
