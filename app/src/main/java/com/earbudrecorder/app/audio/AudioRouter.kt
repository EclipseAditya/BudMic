package com.earbudrecorder.app.audio

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AudioRouter(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val runtimeApi = Build.VERSION.SDK_INT
    private val runtimeRelease = Build.VERSION.RELEASE

    private val _availableBtMics = MutableStateFlow<List<AudioDeviceInfo>>(emptyList())
    val availableBtMics: StateFlow<List<AudioDeviceInfo>> = _availableBtMics.asStateFlow()

    private val _activeDeviceId = MutableStateFlow<Int?>(null)
    val activeDeviceId: StateFlow<Int?> = _activeDeviceId.asStateFlow()

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
            logDevices("added", addedDevices)
            refreshDevices()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
            logDevices("removed", removedDevices)
            refreshDevices()
        }
    }

    init {
        Log.i(TAG, "Running on Android $runtimeRelease (API $runtimeApi)")
        Log.i(TAG, "Initial audio mode=${audioManager.mode}")
        audioManager.registerAudioDeviceCallback(audioDeviceCallback, null)
        refreshDevices()
    }

    fun refreshDevices() {
        val btDevices = if (runtimeApi >= Build.VERSION_CODES.S) {
            audioManager.availableCommunicationDevices.filter { info ->
                info.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    info.type == AudioDeviceInfo.TYPE_BLE_HEADSET
            }
        } else {
            audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS).filter { info ->
                info.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    info.type == AudioDeviceInfo.TYPE_BLE_HEADSET
            }
        }

        _availableBtMics.value = btDevices
        if (_activeDeviceId.value != null && btDevices.none { it.id == _activeDeviceId.value }) {
            Log.w(TAG, "Previously active BT device is no longer available")
            _activeDeviceId.value = null
        }

        Log.i(TAG, "Discovered ${btDevices.size} BT mic device(s)")
        if (runtimeApi >= Build.VERSION_CODES.S) {
            Log.i(TAG, "Communication devices available=${audioManager.availableCommunicationDevices.size}")
            audioManager.availableCommunicationDevices.forEach { info ->
                Log.i(TAG, "Comm device id=${info.id}, name=${info.productName}, type=${deviceTypeLabel(info.type)}")
            }
        }
        btDevices.forEach { device ->
            Log.i(TAG, "BT candidate id=${device.id}, name=${device.productName}, type=${deviceTypeLabel(device.type)}")
        }
    }

    fun routeToMic(device: AudioDeviceInfo?): Boolean {
        Log.i(TAG, "routeToMic requested for device=${device?.id}:${device?.productName}")
        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        Log.i(TAG, "Audio mode switched to MODE_IN_COMMUNICATION")

        return if (runtimeApi >= Build.VERSION_CODES.S) {
            if (device == null) {
                Log.w(TAG, "No selected device for communication routing")
                false
            } else {
                Log.i(TAG, "Using modern communication device routing")
                val success = audioManager.setCommunicationDevice(device)
                val current = audioManager.communicationDevice
                Log.i(TAG, "setCommunicationDevice success=$success, current=${current?.id}:${current?.productName}")
                if (success) {
                    _activeDeviceId.value = device.id
                } else {
                    Log.w(TAG, "Routing failed. Check BT profile support and current call/audio focus state")
                }
                success
            }
        } else {
            Log.i(TAG, "Using legacy SCO routing fallback")
            @Suppress("DEPRECATION")
            audioManager.isBluetoothScoOn = true
            @Suppress("DEPRECATION")
            audioManager.startBluetoothSco()
            _activeDeviceId.value = device?.id
            Log.i(TAG, "SCO requested. Some devices need 2-5 seconds before mic becomes active")
            true
        }
    }

    fun clearRouting() {
        Log.i(TAG, "Clearing communication routing")
        if (runtimeApi >= Build.VERSION_CODES.S) {
            audioManager.clearCommunicationDevice()
            Log.i(TAG, "Communication device cleared. current=${audioManager.communicationDevice?.id}")
        } else {
            @Suppress("DEPRECATION")
            audioManager.stopBluetoothSco()
            @Suppress("DEPRECATION")
            audioManager.isBluetoothScoOn = false
        }

        _activeDeviceId.value = null
        audioManager.mode = AudioManager.MODE_NORMAL
        Log.i(TAG, "Audio mode restored to MODE_NORMAL")
    }

    fun release() {
        clearRouting()
        audioManager.unregisterAudioDeviceCallback(audioDeviceCallback)
    }

    private fun logDevices(event: String, devices: Array<out AudioDeviceInfo>) {
        devices.forEach { device ->
            Log.i(TAG, "Device $event: id=${device.id}, name=${device.productName}, type=${deviceTypeLabel(device.type)}")
        }
    }

    private fun deviceTypeLabel(type: Int): String {
        return when (type) {
            AudioDeviceInfo.TYPE_BLE_HEADSET -> "BLE_HEADSET"
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "BLUETOOTH_SCO"
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "BLUETOOTH_A2DP"
            AudioDeviceInfo.TYPE_BUILTIN_MIC -> "BUILTIN_MIC"
            AudioDeviceInfo.TYPE_WIRED_HEADSET -> "WIRED_HEADSET"
            else -> "TYPE_$type"
        }
    }

    companion object {
        private const val TAG = "AudioRouter"
    }
}
