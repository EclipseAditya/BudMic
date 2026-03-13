package com.earbudrecorder.app.recording

import android.content.ContentValues
import android.content.Context
import android.media.AudioDeviceInfo
import android.media.MediaRecorder
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import com.earbudrecorder.app.audio.AudioRouter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RecorderController(
    private val context: Context,
    private val audioRouter: AudioRouter
) {

    private var mediaRecorder: MediaRecorder? = null
    private var outputPath: String? = null
    private var paused = false

    fun isRecording(): Boolean = mediaRecorder != null

    fun isPaused(): Boolean = paused

    fun startRecording(selectedDevice: AudioDeviceInfo): Result<String> {
        if (mediaRecorder != null) {
            Log.w(TAG, "startRecording ignored because a recording is already in progress")
            return Result.failure(IllegalStateException("Recording already in progress"))
        }

        Log.i(
            TAG,
            "startRecording requested for device id=${selectedDevice.id}, name=${selectedDevice.productName}, type=${selectedDevice.type}"
        )

        val routed = audioRouter.routeToMic(selectedDevice)
        if (!routed) {
            Log.e(TAG, "Audio routing failed before recorder init")
            return Result.failure(IllegalStateException("Unable to route to selected earbud mic"))
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "EARBUD_$timestamp.m4a"
        val recordingDirectory =
            context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
        val file = java.io.File(recordingDirectory, fileName)

        return try {
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.VOICE_RECOGNITION)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(16000)
                setAudioEncodingBitRate(128000)
                setOutputFile(file.absolutePath)
                Log.i(TAG, "Preparing MediaRecorder output=${file.absolutePath}")
                prepare()
                start()
            }

            mediaRecorder = recorder
            outputPath = file.absolutePath
            paused = false
            Log.i(TAG, "Recording started: ${file.absolutePath}")
            Result.success(file.absolutePath)
        } catch (t: Throwable) {
            Log.e(TAG, "startRecording failed", t)
            cleanupOnFailure()
            Result.failure(t)
        }
    }

    fun pauseRecording(): Result<Unit> {
        val recorder = mediaRecorder ?: return Result.failure(IllegalStateException("Not recording"))
        return runCatching {
            recorder.pause()
            paused = true
            Log.i(TAG, "Recording paused")
        }
    }

    fun resumeRecording(): Result<Unit> {
        val recorder = mediaRecorder ?: return Result.failure(IllegalStateException("Not recording"))
        return runCatching {
            recorder.resume()
            paused = false
            Log.i(TAG, "Recording resumed")
        }
    }

    fun stopRecording(): Result<UriInsertResult> {
        val recorder = mediaRecorder ?: return Result.failure(IllegalStateException("Not recording"))
        val path = outputPath ?: return Result.failure(IllegalStateException("Output path missing"))
        Log.i(TAG, "Stopping recording from path=$path")

        return try {
            recorder.stop()
            recorder.reset()
            recorder.release()
            mediaRecorder = null
            paused = false

            val inserted = insertToMediaStore(path)
            outputPath = null
            audioRouter.clearRouting()
            Log.i(TAG, "Recording finalized and routed audio reset. mediaUri=${inserted.uri}")
            Result.success(inserted)
        } catch (t: Throwable) {
            Log.e(TAG, "stopRecording failed", t)
            cleanupOnFailure()
            Result.failure(t)
        }
    }

    fun release() {
        mediaRecorder?.runCatching {
            stop()
            reset()
            release()
        }
        mediaRecorder = null
        outputPath = null
        paused = false
        audioRouter.clearRouting()
    }

    private fun cleanupOnFailure() {
        Log.w(TAG, "cleanupOnFailure invoked")
        mediaRecorder?.runCatching {
            reset()
            release()
        }
        mediaRecorder = null
        outputPath = null
        paused = false
        audioRouter.clearRouting()
    }

    private fun insertToMediaStore(path: String): UriInsertResult {
        val file = java.io.File(path)
        Log.i(TAG, "Inserting recording into MediaStore file=${file.name}, size=${file.length()}")
        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, file.name)
            put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4")
            put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/EarbudMicRecorder")
            put(MediaStore.Audio.Media.IS_MUSIC, 0)
        }

        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("Failed to create MediaStore entry")

        resolver.openOutputStream(uri).use { output ->
            file.inputStream().use { input ->
                if (output == null) {
                    throw IllegalStateException("Unable to open MediaStore output stream")
                }
                input.copyTo(output)
            }
        }

        Log.i(TAG, "MediaStore insert complete uri=$uri")

        return UriInsertResult(uri.toString(), file.name)
    }

    data class UriInsertResult(
        val uri: String,
        val displayName: String
    )

    companion object {
        private const val TAG = "RecorderController"
    }
}
