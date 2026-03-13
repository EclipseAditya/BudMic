package com.earbudrecorder.app

import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.earbudrecorder.app.audio.AudioRouter
import com.earbudrecorder.app.recording.RecorderController
import com.earbudrecorder.app.recording.RecordingRepository
import com.earbudrecorder.app.ui.EarbudRecorderApp

class MainActivity : ComponentActivity() {

    private lateinit var audioRouter: AudioRouter
    private lateinit var recorderController: RecorderController
    private lateinit var recordingRepository: RecordingRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        logRuntimeEnvironment()

        audioRouter = AudioRouter(this)
        recorderController = RecorderController(this, audioRouter)
        recordingRepository = RecordingRepository(this)

        setContent {
            EarbudRecorderApp(
                audioRouter = audioRouter,
                recorderController = recorderController,
                recordingRepository = recordingRepository
            )
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        recorderController.release()
        audioRouter.release()
    }

    private fun logRuntimeEnvironment() {
        Log.i(TAG, "Runtime Android release: ${Build.VERSION.RELEASE}")
        Log.i(TAG, "Runtime Android API: ${Build.VERSION.SDK_INT}")
        Log.i(TAG, "Runtime device model: ${Build.MODEL}")
        Log.i(TAG, "Runtime manufacturer: ${Build.MANUFACTURER}")
    }

    companion object {
        private const val TAG = "EarbudRecorder"
    }
}
