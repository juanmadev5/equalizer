package com.jmdev.app.equalizer.feature.equalizer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import com.jmdev.app.equalizer.R
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerBand
import com.jmdev.app.equalizer.feature.equalizer.domain.model.EqualizerBandSpec

private val GAIN_RANGE = EqualizerBandSpec.MIN_GAIN_DB..EqualizerBandSpec.MAX_GAIN_DB
private const val HZ_PER_KHZ = 1000

@Composable
fun EqualizerScreen(
    uiState: EqualizerUiState,
    onToggleEnabled: (Boolean) -> Unit,
    onLimiterToggled: (Boolean) -> Unit,
    onBandGainPreview: (Int, Float) -> Unit,
    onBandGainCommitted: (Int, Float) -> Unit,
    onBassGainPreview: (Float) -> Unit,
    onBassGainCommitted: (Float) -> Unit,
    onTrebleGainPreview: (Float) -> Unit,
    onTrebleGainCommitted: (Float) -> Unit,
    onResetAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(dimensionResource(R.dimen.screen_padding)),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_large)),
    ) {
        EnableEqualizerCard(isEnabled = uiState.isEnabled, onToggleEnabled = onToggleEnabled)

        if (uiState.isGlobalEffectUnavailable) {
            UnavailableWarningCard()
        }

        LimiterCard(isLimiterEnabled = uiState.isLimiterEnabled, onLimiterToggled = onLimiterToggled)

        ToneControlsCard(
            bassGainDb = uiState.bassGainDb,
            trebleGainDb = uiState.trebleGainDb,
            onBassGainPreview = onBassGainPreview,
            onBassGainCommitted = onBassGainCommitted,
            onTrebleGainPreview = onTrebleGainPreview,
            onTrebleGainCommitted = onTrebleGainCommitted,
        )

        GraphicEqualizerCard(
            bands = uiState.bands,
            onBandGainPreview = onBandGainPreview,
            onBandGainCommitted = onBandGainCommitted,
        )

        TextButton(onClick = onResetAll, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text(stringResource(R.string.eq_reset_action))
        }
    }
}

@Composable
private fun cardShape() = RoundedCornerShape(dimensionResource(R.dimen.card_corner_radius))

@Composable
private fun EnableEqualizerCard(isEnabled: Boolean, onToggleEnabled: (Boolean) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = cardShape()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(dimensionResource(R.dimen.card_padding)),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.eq_enable_label), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(R.string.eq_enable_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = isEnabled, onCheckedChange = onToggleEnabled)
        }
    }
}

@Composable
private fun LimiterCard(isLimiterEnabled: Boolean, onLimiterToggled: (Boolean) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = cardShape()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(dimensionResource(R.dimen.card_padding)),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.eq_limiter_label), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(R.string.eq_limiter_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = isLimiterEnabled, onCheckedChange = onLimiterToggled)
        }
    }
}

@Composable
private fun UnavailableWarningCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = cardShape(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
        Text(
            text = stringResource(R.string.eq_unavailable_warning),
            modifier = Modifier.padding(dimensionResource(R.dimen.card_padding)),
            color = MaterialTheme.colorScheme.onErrorContainer,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun ToneControlsCard(
    bassGainDb: Float,
    trebleGainDb: Float,
    onBassGainPreview: (Float) -> Unit,
    onBassGainCommitted: (Float) -> Unit,
    onTrebleGainPreview: (Float) -> Unit,
    onTrebleGainCommitted: (Float) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth(), shape = cardShape()) {
        Column(
            modifier = Modifier.padding(dimensionResource(R.dimen.card_padding)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium)),
        ) {
            Text(text = stringResource(R.string.eq_tone_section_title), style = MaterialTheme.typography.titleMedium)
            ToneSlider(
                label = stringResource(R.string.eq_bass_label),
                frequencyLabel = stringResource(R.string.eq_bass_frequency_label),
                gainDb = bassGainDb,
                contentDescription = stringResource(R.string.eq_bass_slider_content_description),
                onPreview = onBassGainPreview,
                onCommitted = onBassGainCommitted,
            )
            ToneSlider(
                label = stringResource(R.string.eq_treble_label),
                frequencyLabel = stringResource(R.string.eq_treble_frequency_label),
                gainDb = trebleGainDb,
                contentDescription = stringResource(R.string.eq_treble_slider_content_description),
                onPreview = onTrebleGainPreview,
                onCommitted = onTrebleGainCommitted,
            )
        }
    }
}

@Composable
private fun ToneSlider(
    label: String,
    frequencyLabel: String,
    gainDb: Float,
    contentDescription: String,
    onPreview: (Float) -> Unit,
    onCommitted: (Float) -> Unit,
) {
    var sliderValue by remember(gainDb) { mutableFloatStateOf(gainDb) }
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = stringResource(R.string.eq_tone_row_label_format, label, frequencyLabel),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(R.string.eq_gain_value_format, sliderValue),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        Slider(
            value = sliderValue,
            onValueChange = {
                sliderValue = it
                onPreview(it)
            },
            onValueChangeFinished = { onCommitted(sliderValue) },
            valueRange = GAIN_RANGE,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { this.contentDescription = contentDescription },
        )
    }
}

@Composable
private fun GraphicEqualizerCard(
    bands: List<EqualizerBand>,
    onBandGainPreview: (Int, Float) -> Unit,
    onBandGainCommitted: (Int, Float) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth(), shape = cardShape()) {
        Column(modifier = Modifier.padding(dimensionResource(R.dimen.card_padding))) {
            Text(
                text = stringResource(R.string.eq_graphic_section_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = dimensionResource(R.dimen.spacing_medium)),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small)),
            ) {
                bands.forEach { band ->
                    BandColumn(
                        band = band,
                        onPreview = { gainDb -> onBandGainPreview(band.index, gainDb) },
                        onCommitted = { gainDb -> onBandGainCommitted(band.index, gainDb) },
                    )
                }
            }
        }
    }
}

@Composable
private fun BandColumn(
    band: EqualizerBand,
    onPreview: (Float) -> Unit,
    onCommitted: (Float) -> Unit,
) {
    var sliderValue by remember(band.gainDb) { mutableFloatStateOf(band.gainDb) }
    val frequencyLabel = if (band.centerFrequencyHz >= HZ_PER_KHZ) {
        stringResource(R.string.eq_band_frequency_khz_format, (band.centerFrequencyHz / HZ_PER_KHZ).toInt())
    } else {
        stringResource(R.string.eq_band_frequency_hz_format, band.centerFrequencyHz.toInt())
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small)),
    ) {
        Text(
            text = stringResource(R.string.eq_gain_value_format, sliderValue),
            style = MaterialTheme.typography.labelSmall,
        )
        VerticalSlider(
            value = sliderValue,
            onValueChange = {
                sliderValue = it
                onPreview(it)
            },
            onValueChangeFinished = { onCommitted(sliderValue) },
            contentDescription = stringResource(R.string.eq_band_slider_content_description, frequencyLabel),
        )
        Text(
            text = frequencyLabel,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.width(dimensionResource(R.dimen.band_label_min_width)),
        )
    }
}

/**
 * Renders a Material 3 [Slider] as a vertical track. [Modifier.size] first fixes this
 * composable's own footprint to (thickness x trackLength); the [layout] block then measures the
 * real, horizontal [Slider] with those two dimensions swapped (so it lays itself out as
 * trackLength x thickness), reports that measured box back rotated (thickness x trackLength, to
 * match the outer fixed size), and places it centered with a 270-degree rotation layer — which
 * Compose also uses to transform touch input, so dragging still works correctly.
 */
@Composable
private fun VerticalSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    contentDescription: String,
) {
    val trackLength = dimensionResource(R.dimen.band_slider_track_length)
    val thickness = dimensionResource(R.dimen.band_slider_column_width)
    Slider(
        value = value,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        valueRange = GAIN_RANGE,
        modifier = Modifier
            .size(width = thickness, height = trackLength)
            .layout { measurable, constraints ->
                val unrotatedPlaceable = measurable.measure(
                    Constraints.fixed(width = constraints.maxHeight, height = constraints.maxWidth),
                )
                layout(unrotatedPlaceable.height, unrotatedPlaceable.width) {
                    unrotatedPlaceable.placeWithLayer(
                        x = -(unrotatedPlaceable.width - unrotatedPlaceable.height) / 2,
                        y = (unrotatedPlaceable.width - unrotatedPlaceable.height) / 2,
                    ) {
                        rotationZ = DEGREES_VERTICAL
                    }
                }
            }
            .semantics { this.contentDescription = contentDescription },
    )
}

private const val DEGREES_VERTICAL = 270f
