package com.hiloislay.bluetoothchecker

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.hiloislay.bluetoothchecker.ui.DeviceListViewModel
import com.hiloislay.bluetoothchecker.ui.model.AudioDeviceUiModel
import kotlinx.collections.immutable.ImmutableList
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : ComponentActivity() {
    private val viewModel: DeviceListViewModel by viewModel()

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            com.hiloislay.bluetoothchecker.ui.theme.BluetoothCheckerTheme {
                val windowSizeClass = calculateWindowSizeClass(this)
                val uiState by viewModel.uiState.collectAsState()

                var hasPermission by remember { mutableStateOf(false) }
                val permissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { isGranted ->
                    hasPermission = isGranted
                    if (isGranted) {
                        viewModel.onPermissionGranted()
                    }
                }

                LaunchedEffect(Unit) {
                    permissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    if (uiState.error != null && uiState.error != "Permission not granted") {
                        Text(
                            text = uiState.error ?: "Unknown error",
                            modifier = Modifier.padding(innerPadding).padding(16.dp),
                            color = MaterialTheme.colorScheme.error
                        )
                    } else if (uiState.error == "Permission not granted") {
                        Text(
                            text = "Please grant Bluetooth permissions to use this app.",
                            modifier = Modifier.padding(innerPadding).padding(16.dp),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    } else {
                        if (windowSizeClass.widthSizeClass == WindowWidthSizeClass.Compact) {
                            Column(
                                modifier = Modifier
                                    .padding(innerPadding)
                                    .fillMaxSize()
                            ) {
                                DeviceList(
                                    title = "Inputs",
                                    devices = uiState.inputs,
                                    modifier = Modifier.weight(1f)
                                )
                                DeviceList(
                                    title = "Outputs",
                                    devices = uiState.outputs,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .padding(innerPadding)
                                    .fillMaxSize()
                            ) {
                                DeviceList(
                                    title = "Inputs",
                                    devices = uiState.inputs,
                                    modifier = Modifier.weight(1f)
                                )
                                DeviceList(
                                    title = "Outputs",
                                    devices = uiState.outputs,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DeviceList(
    title: String,
    devices: ImmutableList<AudioDeviceUiModel>,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(16.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(devices, key = { it.id }) { device ->
                DeviceCard(device)
            }
        }
    }
}

@Composable
fun DeviceCard(device: AudioDeviceUiModel) {
    val isActive = device.isCallActive || device.isMediaActive
    val borderColor = if (isActive) MaterialTheme.colorScheme.primary else Color.Transparent

    Card(
        modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(2.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = device.name, style = MaterialTheme.typography.bodyLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (device.isCallActive) {
                    Badge(containerColor = MaterialTheme.colorScheme.primary) {
                        Text("Call", modifier = Modifier.padding(4.dp))
                    }
                }
                if (device.isMediaActive) {
                    Badge(containerColor = MaterialTheme.colorScheme.secondary) {
                        Text("Media", modifier = Modifier.padding(4.dp))
                    }
                }
            }
        }
    }
}
