package com.jmdev.app.equalizer.feature.equalizer.data

import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerBandSpec
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerSettings
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

internal object EqualizerPresetJson {
    private const val VERSION = 2

    fun encode(settings: EqualizerSettings): String = JSONObject()
        .put("version", VERSION)
        .put("frequenciesHz", JSONArray(EqualizerBandSpec.CENTER_FREQUENCIES_HZ))
        .put("bandGainsDb", JSONArray(settings.bandGainsDb))
        .put("bassGainDb", settings.bassGainDb.toDouble())
        .put("trebleGainDb", settings.trebleGainDb.toDouble())
        .put("limiterEnabled", settings.isLimiterEnabled)
        .toString(2)

    fun decode(text: String): EqualizerSettings {
        val parser = JSONTokener(text)
        val json = parser.nextValue() as? JSONObject ?: throw IllegalArgumentException("Expected a preset")
        require(parser.nextClean() == '\u0000')
        require(json.get("version") == VERSION) { "Unsupported preset version" }
        val bands = json.getJSONArray("bandGainsDb")
        val frequencies = json.getJSONArray("frequenciesHz")
        require(frequencies.length() == EqualizerBandSpec.BAND_COUNT && bands.length() == frequencies.length())
        require(EqualizerBandSpec.CENTER_FREQUENCIES_HZ.withIndex().all { (index, hz) ->
            (frequencies.get(index) as? Number)?.toDouble() == hz.toDouble()
        })
        val limiter = json.get("limiterEnabled")
        require(limiter is Boolean)
        return EqualizerSettings.DEFAULT.copy(
            bandGainsDb = List(bands.length()) { gain(bands.get(it)) },
            bassGainDb = gain(json.get("bassGainDb")),
            trebleGainDb = gain(json.get("trebleGainDb")),
            isLimiterEnabled = limiter,
        )
    }

    private fun gain(value: Any): Float {
        require(value is Number)
        val gain = value.toDouble()
        require(gain >= EqualizerBandSpec.MIN_GAIN_DB && gain <= EqualizerBandSpec.MAX_GAIN_DB)
        return gain.toFloat()
    }
}
