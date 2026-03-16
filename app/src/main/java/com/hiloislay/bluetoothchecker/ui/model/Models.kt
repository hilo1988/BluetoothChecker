package com.hiloislay.bluetoothchecker.ui.model

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

data class ActiveAudioUiState(
    val inputs: ImmutableList<AudioDeviceUiModel> = persistentListOf(),
    val outputs: ImmutableList<AudioDeviceUiModel> = persistentListOf(),
    val error: String? = null
)

data class AudioDeviceUiModel(
    val id: Int,
    val name: String,
    val type: Int,
    val isCallActive: Boolean,
    val isMediaActive: Boolean
)
