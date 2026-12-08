package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.Z407RemoteScreen
import com.example.ui.Z407ViewModel
import com.example.ui.theme.Z407RemoteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            Z407RemoteTheme {
                val viewModel: Z407ViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions(),
                ) { results ->
                    viewModel.onPermissionsResult(results)
                }

                LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                    viewModel.refreshEnvironmentState()
                }

                LaunchedEffect(Unit) {
                    val required = viewModel.requiredPermissions()
                    if (required.isNotEmpty() && !uiState.hasBluetoothPermissions) {
                        permissionLauncher.launch(required)
                    }
                }

                Z407RemoteScreen(
                    uiState = uiState,
                    onRequestPermissions = {
                        val required = viewModel.requiredPermissions()
                        if (required.isNotEmpty()) {
                            permissionLauncher.launch(required)
                        }
                    },
                    onConnectClick = {
                        val required = viewModel.requiredPermissions()
                        if (required.isNotEmpty() && !uiState.hasBluetoothPermissions) {
                            permissionLauncher.launch(required)
                        } else {
                            viewModel.connect()
                        }
                    },
                    onDisconnectClick = { viewModel.disconnect() },
                    onHandshakeClick = { viewModel.sendHandshake() },
                    onUpdateMac = { newMac -> viewModel.updateMacAddress(newMac) },
                    onCommandClick = { cmd, label, source ->
                        viewModel.sendCommand(cmd, label, source)
                    },
                    onStepVibrate = { viewModel.vibrateStep() },
                    onBassStepButton = { delta -> viewModel.stepBass(delta) },
                    onVolumeStepButton = { delta -> viewModel.stepVolume(delta) },
                    onBassStepCommitted = { target -> viewModel.applyBassStepChange(target) },
                    onVolumeStepCommitted = { target -> viewModel.applyVolumeStepChange(target) },
                    onToggleLogExpanded = { viewModel.toggleLogExpanded() },
                    onClearLogs = { viewModel.clearLogs() },
                    onGetLogsText = { viewModel.formatLogsForClipboard() },
                )
            }
        }
    }
}
