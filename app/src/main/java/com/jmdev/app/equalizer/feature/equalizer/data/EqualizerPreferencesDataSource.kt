package com.jmdev.app.equalizer.feature.equalizer.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerBandSpec
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Wraps the Preferences DataStore that persists the user's equalizer settings. */
@Singleton
class EqualizerPreferencesDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    val settings: Flow<EqualizerSettings> = dataStore.data.map { preferences ->
        EqualizerSettings(
            isEnabled = preferences[IS_ENABLED_KEY] ?: EqualizerSettings.DEFAULT.isEnabled,
            bandGainsDb = BAND_GAIN_KEYS.map { key -> preferences[key] ?: DEFAULT_GAIN_DB },
            bassGainDb = preferences[BASS_GAIN_KEY] ?: DEFAULT_GAIN_DB,
            trebleGainDb = preferences[TREBLE_GAIN_KEY] ?: DEFAULT_GAIN_DB,
            isLimiterEnabled = preferences[IS_LIMITER_ENABLED_KEY] ?: EqualizerSettings.DEFAULT.isLimiterEnabled,
        )
    }

    suspend fun setEnabled(enabled: Boolean) {
        dataStore.edit { it[IS_ENABLED_KEY] = enabled }
    }

    suspend fun setLimiterEnabled(enabled: Boolean) {
        dataStore.edit { it[IS_LIMITER_ENABLED_KEY] = enabled }
    }

    suspend fun setBandGain(bandIndex: Int, gainDb: Float) {
        dataStore.edit { it[BAND_GAIN_KEYS[bandIndex]] = gainDb }
    }

    suspend fun setBassGain(gainDb: Float) {
        dataStore.edit { it[BASS_GAIN_KEY] = gainDb }
    }

    suspend fun setTrebleGain(gainDb: Float) {
        dataStore.edit { it[TREBLE_GAIN_KEY] = gainDb }
    }

    suspend fun savePreset(settings: EqualizerSettings) {
        dataStore.edit { preferences ->
            BAND_GAIN_KEYS.forEachIndexed { index, key -> preferences[key] = settings.bandGainsDb[index] }
            preferences[BASS_GAIN_KEY] = settings.bassGainDb
            preferences[TREBLE_GAIN_KEY] = settings.trebleGainDb
            preferences[IS_LIMITER_ENABLED_KEY] = settings.isLimiterEnabled
        }
    }

    suspend fun resetAll() {
        dataStore.edit { preferences ->
            BAND_GAIN_KEYS.forEach { key -> preferences[key] = DEFAULT_GAIN_DB }
            preferences[BASS_GAIN_KEY] = DEFAULT_GAIN_DB
            preferences[TREBLE_GAIN_KEY] = DEFAULT_GAIN_DB
        }
    }

    private companion object {
        const val DEFAULT_GAIN_DB = 0f
        val IS_ENABLED_KEY = booleanPreferencesKey("is_enabled")
        val IS_LIMITER_ENABLED_KEY = booleanPreferencesKey("is_limiter_enabled")
        val BASS_GAIN_KEY = floatPreferencesKey("bass_gain_db")
        val TREBLE_GAIN_KEY = floatPreferencesKey("treble_gain_db")
        val BAND_GAIN_KEYS = EqualizerBandSpec.CENTER_FREQUENCIES_HZ.map { hz ->
            floatPreferencesKey("band_gain_db_${hz.toInt()}hz")
        }
    }
}
