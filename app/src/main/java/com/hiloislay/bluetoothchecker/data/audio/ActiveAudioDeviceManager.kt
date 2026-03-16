package com.hiloislay.bluetoothchecker.data.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.AudioManager.OnCommunicationDeviceChangedListener
import android.os.Build
import androidx.annotation.RequiresApi
import com.hiloislay.bluetoothchecker.di.AppDispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn

data class ActiveAudioState(
    val inputDevices: List<AudioDeviceInfo> = emptyList(),
    val outputDevices: List<AudioDeviceInfo> = emptyList(),
    val activeCommunicationDevice: AudioDeviceInfo? = null,
    val activeMediaDevices: List<AudioDeviceInfo> = emptyList()
)

class ActiveAudioDeviceManager(
    private val context: Context,
    private val dispatchers: AppDispatchers
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    @RequiresApi(Build.VERSION_CODES.S)
    fun observeAudioState(): Flow<ActiveAudioState> = callbackFlow {
        val sendCurrentState = {
            val inputDevices = audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS).toList()
            val outputDevices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList()

            val activeCommDevice = audioManager.communicationDevice

            val mediaAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .build()

            val activeMedia = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                audioManager.getAudioDevicesForAttributes(mediaAttributes)
            } else {
                emptyList()
            }

            trySend(
                ActiveAudioState(
                    inputDevices = inputDevices,
                    outputDevices = outputDevices,
                    activeCommunicationDevice = activeCommDevice,
                    activeMediaDevices = activeMedia
                )
            )
        }

        val deviceCallback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                sendCurrentState()
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                sendCurrentState()
            }
        }

        val communicationDeviceListener = OnCommunicationDeviceChangedListener { _ ->
            sendCurrentState()
        }

        audioManager.registerAudioDeviceCallback(deviceCallback, null)
        audioManager.addOnCommunicationDeviceChangedListener(context.mainExecutor, communicationDeviceListener)

        // Initial state send
        sendCurrentState()

        awaitClose {
            audioManager.unregisterAudioDeviceCallback(deviceCallback)
            audioManager.removeOnCommunicationDeviceChangedListener(communicationDeviceListener)
        }
    }.flowOn(dispatchers.io)
}
