package com.jmdev.app.equalizer.core.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private const val EQUALIZER_PREFERENCES_NAME = "equalizer_settings"
private val Context.equalizerDataStore: DataStore<Preferences> by preferencesDataStore(
    name = EQUALIZER_PREFERENCES_NAME,
)

@Module
@InstallIn(SingletonComponent::class)
object DataStoreModule {
    @Provides
    @Singleton
    fun provideEqualizerDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        context.equalizerDataStore
}
