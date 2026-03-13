package com.earbudrecorder.app.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private const val PREFS_NAME = "earbud_settings"
private const val KEY_FORMAT = "format"
private const val KEY_QUALITY = "quality"
private const val KEY_AUTO_ROUTE = "auto_route"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

    var selectedFormat by rememberSaveable { mutableStateOf(prefs.getString(KEY_FORMAT, "MPEG4") ?: "MPEG4") }
    var selectedQuality by rememberSaveable { mutableStateOf(prefs.getString(KEY_QUALITY, "Medium") ?: "Medium") }
    var autoRouteOnOpen by rememberSaveable { mutableStateOf(prefs.getBoolean(KEY_AUTO_ROUTE, false)) }

    var formatExpanded by remember { mutableStateOf(false) }
    var qualityExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Output Format")
        ExposedDropdownMenuBox(
            expanded = formatExpanded,
            onExpandedChange = { formatExpanded = !formatExpanded }
        ) {
            TextField(
                modifier = Modifier.menuAnchor(),
                value = selectedFormat,
                onValueChange = {},
                readOnly = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = formatExpanded) }
            )
            DropdownMenu(expanded = formatExpanded, onDismissRequest = { formatExpanded = false }) {
                listOf("MPEG4", "3GP").forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            selectedFormat = option
                            prefs.edit().putString(KEY_FORMAT, option).apply()
                            formatExpanded = false
                        }
                    )
                }
            }
        }

        Text("Quality")
        ExposedDropdownMenuBox(
            expanded = qualityExpanded,
            onExpandedChange = { qualityExpanded = !qualityExpanded }
        ) {
            TextField(
                modifier = Modifier.menuAnchor(),
                value = selectedQuality,
                onValueChange = {},
                readOnly = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = qualityExpanded) }
            )
            DropdownMenu(expanded = qualityExpanded, onDismissRequest = { qualityExpanded = false }) {
                listOf("Low", "Medium", "High").forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            selectedQuality = option
                            prefs.edit().putString(KEY_QUALITY, option).apply()
                            qualityExpanded = false
                        }
                    )
                }
            }
        }

        androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Switch(checked = autoRouteOnOpen, onCheckedChange = {
                autoRouteOnOpen = it
                prefs.edit().putBoolean(KEY_AUTO_ROUTE, it).apply()
            })
            Text("Auto-route on app open")
        }
    }
}
