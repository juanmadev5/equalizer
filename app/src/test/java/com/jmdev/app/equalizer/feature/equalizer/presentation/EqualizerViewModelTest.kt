package com.jmdev.app.equalizer.feature.equalizer.presentation

import app.cash.turbine.test
import com.jmdev.app.equalizer.feature.equalizer.domain.EqualizerRepository
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerBandSpec
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerEngineStatus
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerSettings
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EqualizerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository = mockk<EqualizerRepository>()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `given the engine is enabled and the user wants it on, when collecting ui state, then it reports enabled with all bands`() = runTest {
        // Given
        val settingsFlow = MutableStateFlow(EqualizerSettings.DEFAULT.copy(isEnabled = true))
        val statusFlow = MutableStateFlow(EqualizerEngineStatus.ENABLED)
        every { repository.settings } returns settingsFlow
        every { repository.engineStatus } returns statusFlow
        val sut = EqualizerViewModel(repository)

        // When / Then
        sut.uiState.test {
            skipItems(1) // the stateIn seed value, emitted before the combine() result
            val state = awaitItem()
            assertTrue(state.isEnabled)
            assertFalse(state.isGlobalEffectUnavailable)
            assertEquals(EqualizerBandSpec.BAND_COUNT, state.bands.size)
        }
    }

    @Test
    fun `given the global effect is unavailable, when collecting ui state, then it reports disabled with a warning`() = runTest {
        // Given
        val settingsFlow = MutableStateFlow(EqualizerSettings.DEFAULT.copy(isEnabled = true))
        val statusFlow = MutableStateFlow(EqualizerEngineStatus.UNAVAILABLE)
        every { repository.settings } returns settingsFlow
        every { repository.engineStatus } returns statusFlow
        val sut = EqualizerViewModel(repository)

        // When / Then
        sut.uiState.test {
            skipItems(1) // the stateIn seed value, emitted before the combine() result
            val state = awaitItem()
            assertFalse(state.isEnabled)
            assertTrue(state.isGlobalEffectUnavailable)
        }
    }
}
