package com.earbudrecorder.app.ui

import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.os.SystemClock
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.earbudrecorder.app.audio.AudioRouter
import com.earbudrecorder.app.permissions.PermissionHelper
import com.earbudrecorder.app.recording.RecorderController
import com.earbudrecorder.app.recording.RecordingRepository
import kotlinx.coroutines.delay

private enum class AppScreen {
    HOME,
    RECORDINGS,
    SETTINGS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EarbudRecorderApp(
    audioRouter: AudioRouter,
    recorderController: RecorderController,
    recordingRepository: RecordingRepository
) {
    val context = LocalContext.current
    val permissions = PermissionHelper.requiredPermissions()

    var currentScreen by rememberSaveable { mutableStateOf(AppScreen.HOME) }
    var hasAllPermissions by remember {
        mutableStateOf(
            permissions.all { permission ->
                ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
            }
        )
    }

    LaunchedEffect(Unit) {
        Log.i(TAG, "Required permissions=${permissions.joinToString()}")
        Log.i(TAG, "Initial permission state granted=$hasAllPermissions")
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasAllPermissions = result.values.all { it }
        Log.i(TAG, "Permission result map=$result, granted=$hasAllPermissions")
        if (!hasAllPermissions) {
            Toast.makeText(
                context,
                "Mic and Bluetooth permission are required.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Earbud Mic Recorder") })
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { currentScreen = AppScreen.HOME }) { Text("Home") }
                TextButton(onClick = { currentScreen = AppScreen.RECORDINGS }) { Text("Recordings") }
                TextButton(onClick = { currentScreen = AppScreen.SETTINGS }) { Text("Settings") }
            }

            if (!hasAllPermissions) {
                PermissionCard(
                    onRequest = { permissionLauncher.launch(permissions) }
                )
            }

            when (currentScreen) {
                AppScreen.HOME -> HomeScreen(
                    hasPermissions = hasAllPermissions,
                    audioRouter = audioRouter,
                    recorderController = recorderController
                )

                AppScreen.RECORDINGS -> RecordingsScreen(repository = recordingRepository)

                AppScreen.SETTINGS -> SettingsScreen()
            }
        }
    }
}

@Composable
private fun PermissionCard(onRequest: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Allow mic and nearby Bluetooth devices to use your earbuds microphone.",
                style = MaterialTheme.typography.bodyMedium
            )
            Button(onClick = onRequest) {
                Text("Grant Permissions")
            }
        }
    }
}

@Composable
private fun HomeScreen(
    hasPermissions: Boolean,
    audioRouter: AudioRouter,
    recorderController: RecorderController
) {
    val context = LocalContext.current
    val devices by audioRouter.availableBtMics.collectAsState()
    val activeDeviceId by audioRouter.activeDeviceId.collectAsState()

    var selectedDeviceId by rememberSaveable { mutableStateOf<Int?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }
    var startTimestamp by remember { mutableLongStateOf(0L) }
    var elapsedMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(devices) {
        Log.i(TAG, "Home device refresh count=${devices.size}, selectedId=$selectedDeviceId")
        if (selectedDeviceId != null && devices.none { it.id == selectedDeviceId }) {
            selectedDeviceId = null
            if (isRecording) {
                Log.w(TAG, "Selected earbud disconnected during recording")
                val stopResult = recorderController.stopRecording()
                isRecording = false
                isPaused = false
                elapsedMs = 0
                Toast.makeText(
                    context,
                    if (stopResult.isSuccess) "Earbuds disconnected. Recording stopped." else "Recording stopped due to disconnect.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    LaunchedEffect(isRecording) {
        while (isRecording) {
            if (!isPaused) {
                elapsedMs = SystemClock.elapsedRealtime() - startTimestamp
            }
            delay(250)
        }
    }

    val selectedDevice = devices.firstOrNull { it.id == selectedDeviceId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Runtime route: ${if (activeDeviceId != null) "BT active" else "Not routed"}",
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = if (devices.isEmpty()) {
                "No BT mic detected."
            } else {
                "Available BT mics: ${devices.size}"
            },
            style = MaterialTheme.typography.bodyMedium
        )

        OutlinedButton(
            enabled = devices.isNotEmpty() && !isRecording,
            onClick = { menuExpanded = true }
        ) {
            val deviceLabel = selectedDevice?.let { readableName(it) } ?: "Select Earbud Mic"
            Text(deviceLabel)
        }

        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
            devices.forEach { device ->
                DropdownMenuItem(
                    text = { Text(readableName(device)) },
                    onClick = {
                        selectedDeviceId = device.id
                        Log.i(TAG, "User selected device id=${device.id}, name=${device.productName}")
                        menuExpanded = false
                    }
                )
            }
        }

        Button(
            enabled = hasPermissions && selectedDevice != null,
            onClick = {
                if (!isRecording) {
                    val targetDevice = selectedDevice ?: return@Button
                    Log.i(TAG, "Record button pressed with selected device id=${targetDevice.id}")
                    Toast.makeText(context, "Connecting to earbud mic...", Toast.LENGTH_SHORT).show()
                    val result = recorderController.startRecording(targetDevice)
                    if (result.isSuccess) {
                        startTimestamp = SystemClock.elapsedRealtime()
                        elapsedMs = 0
                        isRecording = true
                        isPaused = false
                        Toast.makeText(context, "Recording started", Toast.LENGTH_SHORT).show()
                    } else {
                        Log.e(TAG, "Failed to start recording", result.exceptionOrNull())
                        Toast.makeText(
                            context,
                            result.exceptionOrNull()?.message ?: "Could not start recording",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } else {
                    Log.i(TAG, "Stop button pressed")
                    val stopResult = recorderController.stopRecording()
                    isRecording = false
                    isPaused = false
                    elapsedMs = 0
                    if (stopResult.isSuccess) {
                        val uri = stopResult.getOrThrow().uri
                        Toast.makeText(context, "Saved: $uri", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(
                            context,
                            stopResult.exceptionOrNull()?.message ?: "Failed to save recording",
                            Toast.LENGTH_LONG
                        ).show()
                        Log.e(TAG, "Failed to stop/save recording", stopResult.exceptionOrNull())
                    }
                }
            }
        ) {
            Text(if (isRecording) "Stop" else "Record")
        }

        if (isRecording) {
            OutlinedButton(onClick = {
                if (!isPaused) {
                    val pauseResult = recorderController.pauseRecording()
                    if (pauseResult.isSuccess) {
                        isPaused = true
                        Toast.makeText(context, "Paused", Toast.LENGTH_SHORT).show()
                        Log.i(TAG, "Pause pressed")
                    }
                } else {
                    val beforeResume = elapsedMs
                    val resumeResult = recorderController.resumeRecording()
                    if (resumeResult.isSuccess) {
                        startTimestamp = SystemClock.elapsedRealtime() - beforeResume
                        isPaused = false
                        Toast.makeText(context, "Resumed", Toast.LENGTH_SHORT).show()
                        Log.i(TAG, "Resume pressed")
                    }
                }
            }) {
                Text(if (isPaused) "Resume" else "Pause")
            }
        }

        if (isRecording) {
            Text(
                text = if (isPaused) "Paused: ${formatDuration(elapsedMs)}" else "Recording: ${formatDuration(elapsedMs)}",
                style = MaterialTheme.typography.titleMedium
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "This MVP enforces explicit device selection before recording.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

private fun readableName(device: AudioDeviceInfo): String {
    val type = when (device.type) {
        AudioDeviceInfo.TYPE_BLE_HEADSET -> "LE"
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "SCO"
        else -> "OTHER"
    }
    return "${device.productName} ($type)"
}

private fun formatDuration(ms: Long): String {
    val totalSeconds = ms / 1000
    val min = totalSeconds / 60
    val sec = totalSeconds % 60
    return String.format("%02d:%02d", min, sec)
}

private const val TAG = "EarbudUi"
