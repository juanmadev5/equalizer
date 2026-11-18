package com.jmdev.app.equalizer.core.di

import com.jmdev.app.equalizer.feature.equalizer.data.AndroidEqualizerServiceController
import com.jmdev.app.equalizer.feature.equalizer.data.EqualizerEngineDataSource
import com.jmdev.app.equalizer.feature.equalizer.data.EqualizerRepositoryImpl
import com.jmdev.app.equalizer.feature.equalizer.data.SessionBroadcastEqualizerEngine
import com.jmdev.app.equalizer.feature.equalizer.domain.EqualizerRepository
import com.jmdev.app.equalizer.feature.equalizer.domain.EqualizerServiceController
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
interface EqualizerModule {
    @Binds
    @Singleton
    fun bindEqualizerRepository(impl: EqualizerRepositoryImpl): EqualizerRepository

    @Binds
    @Singleton
    fun bindEqualizerEngineDataSource(impl: SessionBroadcastEqualizerEngine): EqualizerEngineDataSource

    @Binds
    @Singleton
    fun bindEqualizerServiceController(impl: AndroidEqualizerServiceController): EqualizerServiceController
}
