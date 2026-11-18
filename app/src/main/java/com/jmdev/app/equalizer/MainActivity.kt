package com.jmdev.app.equalizer

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import com.jmdev.app.equalizer.feature.equalizer.presentation.EqualizerScreen
import com.jmdev.app.equalizer.feature.equalizer.presentation.EqualizerViewModel
import com.jmdev.app.equalizer.ui.theme.EqualizerTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: EqualizerViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EqualizerTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val notificationPermissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission(),
                ) { /* The service still starts even if the notification stays hidden. */ }
                val snackbarHostState = remember { SnackbarHostState() }
                val coroutineScope = rememberCoroutineScope()
                val restartPlaybackHint = stringResource(R.string.eq_restart_playback_hint)

                Scaffold(
                    topBar = {
                        CenterAlignedTopAppBar(title = { Text(stringResource(R.string.eq_title)) })
                    },
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                ) { innerPadding ->
                    EqualizerScreen(
                        uiState = uiState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        onToggleEnabled = { enabled ->
                            if (enabled) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                coroutineScope.launch { snackbarHostState.showSnackbar(restartPlaybackHint) }
                            }
                            viewModel.onToggleEnabled(enabled)
                        },
                        onLimiterToggled = viewModel::onLimiterToggled,
                        onBandGainPreview = viewModel::onBandGainPreview,
                        onBandGainCommitted = viewModel::onBandGainCommitted,
                        onBassGainPreview = viewModel::onBassGainPreview,
                        onBassGainCommitted = viewModel::onBassGainCommitted,
                        onTrebleGainPreview = viewModel::onTrebleGainPreview,
                        onTrebleGainCommitted = viewModel::onTrebleGainCommitted,
                        onResetAll = viewModel::onResetAll,
                    )
                }
            }
        }
    }
}
