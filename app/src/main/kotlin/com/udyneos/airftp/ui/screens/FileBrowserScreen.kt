package com.udyneos.airftp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.udyneos.airftp.ui.UiState

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun FileBrowserScreen(state: UiState, onAction: (String) -> Unit, modifier: Modifier = Modifier) {
    var selected by remember(state.browserPath) { mutableStateOf(setOf<Int>()) }
    val sendMode = state.browserPurpose == 1

    Column(modifier.fillMaxSize()) {
        TopAppBar(title = { Text(browserTitle(state.browserPurpose)) }, navigationIcon = {
            Button(onClick = { onAction("BCLOSE") }) { Text("Tutup") }
        })
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(state.browserPath, style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onAction("BUP") }) { Text("Naik") }
                Button(onClick = { onAction("BNEWDIR") }) { Text("Folder baru") }
                if (!sendMode) {
                    Button(onClick = { onAction("BDIR") }) { Text("Pilih folder ini") }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onAction("BGO|/sdcard") }) { Text("Internal") }
                Button(onClick = { onAction("BGO|/sdcard/Download") }) { Text("Download") }
                Button(onClick = { onAction("BGO|/sdcard/Android/data") }) { Text("Data") }
                Button(onClick = { onAction("BGO|/sdcard/Android/obb") }) { Text("OBB") }
            }
            if (state.browserEntries.isEmpty()) {
                Text("Folder kosong atau tidak bisa dibaca", style = MaterialTheme.typography.bodySmall)
            } else {
                LazyColumn(Modifier.weight(1f)) {
                    itemsIndexed(state.browserEntries) { i, e ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (sendMode && !e.isDir) {
                                Checkbox(
                                    checked = selected.contains(i),
                                    onCheckedChange = {
                                        selected = if (selected.contains(i)) selected - i else selected + i
                                    }
                                )
                            }
                            Button(
                                onClick = {
                                    if (e.isDir) onAction("BOPEN|$i") else if (sendMode) {
                                        selected = if (selected.contains(i)) selected - i else selected + i
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("${if (e.isDir) "[DIR] " else ""}${e.name}")
                            }
                        }
                    }
                }
            }
            if (sendMode) {
                Button(
                    onClick = { onAction("BFILES|${selected.sorted().joinToString(",")}") },
                    enabled = selected.isNotEmpty()
                ) { Text("Tambah ${selected.size} item") }
            }
        }
    }
}

private fun browserTitle(purpose: Int): String = when (purpose) {
    1 -> "Pilih file kirim"
    2 -> "Pilih folder terima"
    5 -> "Pilih folder backup"
    else -> "Jelajah file"
}