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
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.jmdev.app.equalizer.feature.equalizer.domain.EqualizerRepository
import com.jmdev.app.equalizer.feature.equalizer.domain.EqualizerServiceController
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.jmdev.app.equalizer.feature.equalizer.presentation.EqualizerScreen
import com.jmdev.app.equalizer.feature.equalizer.presentation.EqualizerViewModel
import com.jmdev.app.equalizer.ui.theme.EqualizerTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: EqualizerViewModel by viewModels()

    @Inject lateinit var repository: EqualizerRepository
    @Inject lateinit var serviceController: EqualizerServiceController
    private var restoreService: Job? = null

    override fun onResume() {
        super.onResume()
        restoreService = lifecycleScope.launch {
            if (repository.settings.first().isEnabled) serviceController.start()
        }
    }

    override fun onPause() {
        restoreService?.cancel()
        super.onPause()
    }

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

                Scaffold(
                    topBar = {
                        CenterAlignedTopAppBar(title = { Text(stringResource(R.string.eq_title)) })
                    },
                ) { innerPadding ->
                    EqualizerScreen(
                        uiState = uiState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        onToggleEnabled = { enabled ->
                            restoreService?.cancel()
                            if (enabled) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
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
