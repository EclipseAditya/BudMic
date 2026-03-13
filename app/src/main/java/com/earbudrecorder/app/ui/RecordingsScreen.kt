package com.earbudrecorder.app.ui

import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.earbudrecorder.app.recording.RecordingRepository
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun RecordingsScreen(repository: RecordingRepository) {
    val context = LocalContext.current
    var items by remember { mutableStateOf(emptyList<RecordingRepository.RecordingItem>()) }

    LaunchedEffect(Unit) {
        items = repository.loadRecordings()
    }

    if (items.isEmpty()) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            Text(
                text = "No recordings yet",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(items, key = { it.uri }) { item ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(item.displayName, style = MaterialTheme.typography.titleMedium)
                    Text(formatDate(item.date.time), style = MaterialTheme.typography.bodySmall)
                    Text("Duration ${formatDuration(item.durationMs)}", style = MaterialTheme.typography.bodySmall)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            play(context, item.uri)
                        }) {
                            Text("Play")
                        }

                        Button(onClick = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "audio/*"
                                putExtra(Intent.EXTRA_STREAM, Uri.parse(item.uri))
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(share, "Share recording"))
                        }) {
                            Text("Share")
                        }

                        Button(onClick = {
                            val deleted = repository.deleteRecording(item.uri)
                            if (deleted) {
                                items = repository.loadRecordings()
                            }
                            Toast.makeText(
                                context,
                                if (deleted) "Deleted" else "Delete failed",
                                Toast.LENGTH_SHORT
                            ).show()
                        }) {
                            Text("Delete")
                        }
                    }
                }
            }
        }
    }
}

private fun formatDate(epochMs: Long): String {
    val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    return formatter.format(epochMs)
}

private fun play(context: android.content.Context, uri: String) {
    runCatching {
        val player = MediaPlayer().apply {
            setDataSource(context, Uri.parse(uri))
            prepare()
            start()
            setOnCompletionListener {
                it.release()
            }
        }
    }.onFailure {
        Toast.makeText(context, "Playback failed", Toast.LENGTH_SHORT).show()
    }
}

private fun formatDuration(ms: Long): String {
    val totalSeconds = ms / 1000
    val min = totalSeconds / 60
    val sec = totalSeconds % 60
    return String.format("%02d:%02d", min, sec)
}
