package com.udyneos.airftp.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.udyneos.airftp.ui.UiState
import com.udyneos.airftp.ui.components.ContextSheet
import com.udyneos.airftp.ui.components.HeaderBar

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LocalScreen(
    state: UiState,
    onAction: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var contextItems by remember { mutableStateOf<List<String>?>(null) }
    var contextTitle by remember { mutableStateOf("") }

    Column(modifier.fillMaxSize()) {
        HeaderBar(
            title = if (state.fmSelection.isEmpty()) (state.fmPath.substringAfterLast('/').ifEmpty { "Lokal" }) else "${state.fmSelection.size} dipilih",
            showBack = state.fmPath != "/sdcard" && state.fmPath != "/storage/emulated/0",
            onBack = { onAction("FM|UP") },
            onMenu = {
                contextTitle = "Menu"
                contextItems = listOf("Tampilan daftar/grid", "Folder baru", "Pilih semua", "Segarkan", "Backup APK")
            }
        )

        OutlinedTextField(
            value = state.fmFilter,
            onValueChange = { onAction("FM|FIND|$it") },
            label = { Text("Cari") },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
        )

        // Quick access cards
        androidx.compose.foundation.lazy.LazyRow(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Download", "DCIM", "Pictures", "Data", "OBB").forEach { q ->
                item {
                    val path = if (q == "Data") "/sdcard/Android/data" else if (q == "OBB") "/sdcard/Android/obb" else "/sdcard/$q"
                    Card(
                        modifier = Modifier.clickable { onAction("FM|GO|$path") },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Text(q, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        Box(
            Modifier
                .weight(1f)
                .combinedClickable(
                    onClick = {},
                    onLongClick = {
                        contextTitle = "Menu"
                        contextItems = listOf("Tampilan daftar/grid", "Folder baru", "Pilih semua", "Segarkan", "Backup APK")
                    }
                )
        ) {
            if (state.fmGrid) {
                LazyVerticalGrid(columns = GridCells.Adaptive(96.dp), modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(state.fmEntries) { i, e ->
                        Column(
                            Modifier
                                .padding(6.dp)
                                .combinedClickable(
                                    onClick = { onAction("FM|OPEN|$i") },
                                    onLongClick = {
                                        if (!state.fmSelection.contains(i)) onAction("FM|SEL|$i")
                                        contextTitle = e.name
                                        contextItems = listOf("Salin", "Potong", "Hapus", "Ubah nama", "Properti")
                                    }
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(e.name, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    itemsIndexed(state.fmEntries) { i, e ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = { onAction("FM|OPEN|$i") },
                                    onLongClick = {
                                        if (!state.fmSelection.contains(i)) onAction("FM|SEL|$i")
                                        contextTitle = e.name
                                        contextItems = listOf("Salin", "Potong", "Hapus", "Ubah nama", "Properti")
                                    }
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = state.fmSelection.contains(i),
                                onCheckedChange = { onAction("FM|SEL|$i") }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(e.name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(if (e.isDir) "Folder" else formatSize(e.size), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if (state.fmSelection.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Salin" to "COPY", "Potong" to "CUT", "Hapus" to "DEL", "Kirim" to "SEND").forEach { (label, op) ->
                    androidx.compose.material3.Button(onClick = { onAction("FM|$op|${state.fmSelection.sorted().joinToString(",")}") }) { Text(label) }
                }
            }
        }
    }

    contextItems?.let { items ->
        ContextSheet(
            title = contextTitle,
            items = items,
            onDismiss = { contextItems = null },
            onItemClick = { idx ->
                contextItems = null
                val label = items.getOrElse(idx) { "" }
                val indices = state.fmSelection.sorted().joinToString(",")
                when (label) {
                    "Salin" -> onAction("FM|COPY|$indices")
                    "Potong" -> onAction("FM|CUT|$indices")
                    "Hapus" -> onAction("FM|DEL|$indices")
                    "Ubah nama" -> onAction("FM|REN|$indices")
                    "Properti" -> onAction("FM|PROP|$indices")
                    "Tampilan daftar/grid" -> onAction("FM|GRID")
                    "Folder baru" -> onAction("FM|NEW")
                    "Pilih semua" -> onAction("FM|SELALL")
                    "Segarkan" -> onAction("FM|REF")
                    "Backup APK" -> onAction("APK|OPEN")
                    else -> onAction("FM|CTX|$idx")
                }
            }
        )
    }
}

private fun formatSize(bytes: Long): String {
    var v = bytes.toDouble()
    val u = arrayOf("B", "KB", "MB", "GB")
    var i = 0
    while (v >= 1024 && i < 3) { v /= 1024; i++ }
    return if (i == 0) "${v.toLong()} B" else String.format("%.1f %s", v, u[i])
}