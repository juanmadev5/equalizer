package com.jmdev.app.equalizer.feature.equalizer.presentation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerBand
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerBandSpec
import org.junit.Rule
import org.junit.Test

class EqualizerScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun highestBandIsDirectlySelectable() {
        val bands = EqualizerBandSpec.CENTER_FREQUENCIES_HZ.mapIndexed { i, hz -> EqualizerBand(i, hz, 0f) }
        compose.setContent {
            EqualizerScreen(EqualizerUiState(bands = bands), {}, {}, { _, _ -> }, { _, _ -> }, {}, {}, {}, {})
        }
        val band = compose.onNode(hasText("16 kHz") and hasClickAction())
        band.assertIsDisplayed().performClick()
        band.assertIsSelected()
    }
}
