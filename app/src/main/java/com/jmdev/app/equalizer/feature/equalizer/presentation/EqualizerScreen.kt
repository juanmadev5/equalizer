package com.jmdev.app.equalizer.feature.equalizer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Surface
import androidx.compose.runtime.key
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import java.math.RoundingMode
import java.util.Locale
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
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(dimensionResource(R.dimen.screen_padding)),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_large)),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingSwitch(stringResource(R.string.eq_enable_label), uiState.isEnabled, onToggleEnabled, Modifier.weight(1f))
            SettingSwitch(stringResource(R.string.eq_limiter_label), uiState.isLimiterEnabled, onLimiterToggled, Modifier.weight(1f))
        }

        if (uiState.isGlobalEffectUnavailable) {
            UnavailableWarningCard()
        }


        GraphicEqualizerCard(
            bands = uiState.bands,
            onBandGainPreview = onBandGainPreview,
            onBandGainCommitted = onBandGainCommitted,
        )

        ToneControlsCard(
            bassGainDb = uiState.bassGainDb,
            trebleGainDb = uiState.trebleGainDb,
            onBassGainPreview = onBassGainPreview,
            onBassGainCommitted = onBassGainCommitted,
            onTrebleGainPreview = onTrebleGainPreview,
            onTrebleGainCommitted = onTrebleGainCommitted,
        )

    }
}

@Composable
private fun cardShape() = RoundedCornerShape(dimensionResource(R.dimen.card_corner_radius))

@Composable
private fun SettingSwitch(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = modifier,
        shape = cardShape(),
        colors = CardDefaults.cardColors(
            containerColor = if (checked) colors.primaryContainer else colors.surfaceContainerHigh,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .toggleable(checked, role = Role.Switch, onValueChange = onChange)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
            }
            Switch(checked, onCheckedChange = null)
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
            Text(text = stringResource(R.string.eq_tone_section_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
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
    frequencyLabel: String? = null,
    gainDb: Float,
    contentDescription: String,
    onPreview: (Float) -> Unit,
    onCommitted: (Float) -> Unit,
) {
    var sliderValue by remember(gainDb) { mutableFloatStateOf(gainDb) }
    val gainLabel = stringResource(R.string.eq_gain_value_format, sliderValue)
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (frequencyLabel != null) {
                Text(
                    text = stringResource(R.string.eq_tone_row_label_format, label, frequencyLabel),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
            }
            var editing by rememberSaveable { mutableStateOf(false) }
            val editLabel = stringResource(R.string.eq_edit_gain, label)
            TextButton(
                onClick = { editing = true },
                modifier = Modifier.semantics { this.contentDescription = editLabel; stateDescription = gainLabel },
            ) {
                Text(gainLabel)
            }
            if (editing) {
                GainEditor(editLabel, sliderValue, onDismiss = { editing = false }) { gain ->
                    sliderValue = gain
                    onCommitted(gain)
                    editing = false
                }
            }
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
                .semantics { this.contentDescription = contentDescription; stateDescription = gainLabel },
        )
    }
}

private val decimalGain = Regex("""[+-]?(?:[0-9]+(?:[.,][0-9]*)?|[.,][0-9]+)""")

@Composable
private fun GainEditor(title: String, initialGain: Float, onDismiss: () -> Unit, onApply: (Float) -> Unit) {
    var input by rememberSaveable { mutableStateOf(String.format(Locale.getDefault(), "%.1f", initialGain)) }
    val gain = remember(input) {
        input.trim().takeIf(decimalGain::matches)?.replace(',', '.')?.toBigDecimalOrNull()
            ?.setScale(1, RoundingMode.HALF_UP)?.toFloat()?.takeIf { it in GAIN_RANGE }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                singleLine = true,
                label = { Text(stringResource(R.string.eq_gain_field)) },
                supportingText = { Text(stringResource(R.string.eq_gain_range,
                    EqualizerBandSpec.MIN_GAIN_DB.toInt(), EqualizerBandSpec.MAX_GAIN_DB.toInt())) },
                isError = input.isNotBlank() && input != "-" && gain == null,
                trailingIcon = {
                    val changeSign = stringResource(R.string.eq_change_sign)
                    TextButton(
                        onClick = { input = if (input.startsWith('-')) input.drop(1) else "-" + input.removePrefix("+") },
                        modifier = Modifier.semantics { contentDescription = changeSign },
                    ) { Text("±") }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { gain?.let(onApply) }),
            )
        },
        confirmButton = {
            TextButton(enabled = gain != null, onClick = { gain?.let(onApply) }) {
                Text(stringResource(R.string.eq_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        },
    )
}

@Composable
private fun GraphicEqualizerCard(
    bands: List<EqualizerBand>,
    onBandGainPreview: (Int, Float) -> Unit,
    onBandGainCommitted: (Int, Float) -> Unit,
) {
    var selectedIndex by rememberSaveable { mutableStateOf(0) }
    Card(modifier = Modifier.fillMaxWidth(), shape = cardShape()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.eq_bands_title), style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() })
            bands.chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { band ->
                        val selected = band.index == selectedIndex
                        Surface(
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.weight(1f).selectable(selected, role = Role.RadioButton) { selectedIndex = band.index },
                        ) {
                            Column(Modifier.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(frequencyLabel(band), style = MaterialTheme.typography.labelLarge)
                                Text(stringResource(R.string.eq_gain_value_format, band.gainDb), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
            bands.firstOrNull { it.index == selectedIndex }?.let { band ->
                key(band.index) {
                    val label = frequencyLabel(band)
                    ToneSlider(label = label, gainDb = band.gainDb,
                        contentDescription = stringResource(R.string.eq_band_slider_content_description, label),
                        onPreview = { onBandGainPreview(band.index, it) },
                        onCommitted = { onBandGainCommitted(band.index, it) })
                }
            }
        }
    }
}

@Composable
private fun frequencyLabel(band: EqualizerBand): String =
    if (band.centerFrequencyHz >= HZ_PER_KHZ) {
        stringResource(R.string.eq_band_frequency_khz_format, (band.centerFrequencyHz / HZ_PER_KHZ).toInt())
    } else {
        stringResource(R.string.eq_band_frequency_hz_format, band.centerFrequencyHz.toInt())
    }
