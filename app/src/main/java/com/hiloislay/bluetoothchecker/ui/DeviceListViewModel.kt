package com.hiloislay.bluetoothchecker.ui

import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hiloislay.bluetoothchecker.data.audio.ActiveAudioDeviceManager
import com.hiloislay.bluetoothchecker.ui.model.ActiveAudioUiState
import com.hiloislay.bluetoothchecker.ui.model.AudioDeviceUiModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.ExperimentalCoroutinesApi

class DeviceListViewModel(
    private val activeAudioDeviceManager: ActiveAudioDeviceManager
) : ViewModel() {

    private val permissionGranted = MutableStateFlow(false)

    fun onPermissionGranted() {
        permissionGranted.value = true
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<ActiveAudioUiState> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        permissionGranted.flatMapLatest { granted ->
            if (granted) {
                activeAudioDeviceManager.observeAudioState()
                    .map { state ->
                val activeCommDeviceAddress = state.activeCommunicationDevice?.address
                val activeCommDeviceType = state.activeCommunicationDevice?.type

                val activeMediaDeviceAddresses = state.activeMediaDevices.map { it.address }
                val activeMediaDeviceTypes = state.activeMediaDevices.map { it.type }

                val activeRecordingDeviceIds = state.activeRecordingDevices.map { it.id }

                val inputs = state.inputDevices.map { device ->
                    val isCommActive = (device.address.isNotEmpty() && device.address == activeCommDeviceAddress) ||
                                       (device.address.isEmpty() && device.type == activeCommDeviceType) ||
                                       (device.id in activeRecordingDeviceIds) // Also check active recording
                    val isMediaActive = (device.address.isNotEmpty() && device.address in activeMediaDeviceAddresses) ||
                                        (device.address.isEmpty() && device.type in activeMediaDeviceTypes)

                    val rawDeviceName = device.productName?.toString() ?: "Unknown Device"
                    val typeName = getDeviceTypeName(device.type)
                    val deviceName = if (rawDeviceName == Build.MODEL) typeName else "$rawDeviceName ($typeName)"

                    AudioDeviceUiModel(
                        id = device.id,
                        name = deviceName,
                        type = device.type,
                        isCallActive = isCommActive,
                        isMediaActive = isMediaActive
                    )
                }.toImmutableList()

                val outputs = state.outputDevices.map { device ->
                    val isCommActive = device.id == state.activeCommunicationDevice?.id
                    val isMediaActive = state.activeMediaDevices.any { it.id == device.id }

                    val rawDeviceName = device.productName?.toString() ?: "Unknown Device"
                    val typeName = getDeviceTypeName(device.type)
                    val deviceName = if (rawDeviceName == Build.MODEL) typeName else "$rawDeviceName ($typeName)"

                    AudioDeviceUiModel(
                        id = device.id,
                        name = deviceName,
                        type = device.type,
                        isCallActive = isCommActive,
                        isMediaActive = isMediaActive
                    )
                }.toImmutableList()

                ActiveAudioUiState(inputs = inputs, outputs = outputs)
            }
            .catch { emit(ActiveAudioUiState(error = it.message)) }
            } else {
                flowOf(ActiveAudioUiState(error = "Permission not granted"))
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ActiveAudioUiState(error = "Permission not granted")
        )
    } else {
        kotlinx.coroutines.flow.MutableStateFlow(ActiveAudioUiState(error = "Unsupported OS version"))
    }
}
