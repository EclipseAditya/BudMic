package com.earbudrecorder.app.recording

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import java.util.Date

class RecordingRepository(private val context: Context) {

    fun loadRecordings(): List<RecordingItem> {
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DURATION
        )

        val selection = "${MediaStore.Audio.Media.DISPLAY_NAME} LIKE ?"
        val selectionArgs = arrayOf("EARBUD_%")
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        val recordings = mutableListOf<RecordingItem>()
        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            sortOrder
        )?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val nameIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val dateIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val durationIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idIndex)
                val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                recordings += RecordingItem(
                    uri = uri.toString(),
                    displayName = cursor.getString(nameIndex) ?: "Recording",
                    date = Date(cursor.getLong(dateIndex) * 1000),
                    durationMs = cursor.getLong(durationIndex)
                )
            }
        }

        return recordings
    }

    fun deleteRecording(uri: String): Boolean {
        val targetUri = android.net.Uri.parse(uri)
        return context.contentResolver.delete(targetUri, null, null) > 0
    }

    data class RecordingItem(
        val uri: String,
        val displayName: String,
        val date: Date,
        val durationMs: Long
    )
}
