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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

                val resolver = applicationContext.contentResolver
                val openPreset = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                    if (uri != null) viewModel.importPreset {
                        val bytes = requireNotNull(resolver.openInputStream(uri)).use { it.readNBytes(MAX_PRESET_BYTES + 1) }
                        require(bytes.size <= MAX_PRESET_BYTES)
                        bytes.toString(Charsets.UTF_8)
                    }
                }
                val createPreset = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument("application/json"),
                ) { uri ->
                    if (uri != null) viewModel.exportPreset { json ->
                        requireNotNull(resolver.openOutputStream(uri, "wt")).bufferedWriter(Charsets.UTF_8).use {
                            it.write(json)
                        }
                    }
                }
                val snackbar = remember { SnackbarHostState() }
                LaunchedEffect(viewModel) {
                    viewModel.transferMessages.collect { snackbar.showSnackbar(getString(it)) }
                }
                var showActionsMenu by remember { mutableStateOf(false) }
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbar) },
                    topBar = {
                        TopAppBar(
                            title = { Text(stringResource(R.string.eq_title)) },
                            actions = {
                                Box {
                                    IconButton(onClick = { showActionsMenu = true }) {
                                        Icon(painterResource(R.drawable.ic_more_vert), stringResource(R.string.more_options))
                                    }
                                    DropdownMenu(showActionsMenu, onDismissRequest = { showActionsMenu = false }) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.eq_reset_action)) },
                                            onClick = {
                                                showActionsMenu = false
                                                viewModel.onResetAll()
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.preset_import)) },
                                            onClick = {
                                                showActionsMenu = false
                                                openPreset.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.preset_export)) },
                                            onClick = {
                                                showActionsMenu = false
                                                createPreset.launch("equalizer.json")
                                            },
                                        )
                                    }
                                }
                            },
                        )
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
                    )
                }
            }
        }
    }
}

private const val MAX_PRESET_BYTES = 64 * 1024
