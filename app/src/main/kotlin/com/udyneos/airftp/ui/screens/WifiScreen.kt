package com.udyneos.airftp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.udyneos.airftp.ui.UiState

@Composable
fun WifiScreen(state: UiState, onAction: (String) -> Unit, modifier: Modifier = Modifier) {
    LazyColumn(modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(12.dp)) {
                    Text("Izin Wi-Fi", style = MaterialTheme.typography.titleSmall)
                    Text(state.netPermMsg, style = MaterialTheme.typography.bodySmall)
                    if (!state.netPermOk) {
                        Button(onClick = { onAction("NET_PERM") }) { Text("Berikan izin") }
                    }
                }
            }
        }
        item {
            Card {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Terima", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        Switch(checked = state.listening, onCheckedChange = { onAction(if (state.listening) "RX_OFF" else "RX_ON") })
                    }
                    if (state.listening) {
                        Text("Alamat: ${state.netAddr}", style = MaterialTheme.typography.bodySmall)
                        Text("PIN: ${state.netPin}", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.error)
                        Button(onClick = { onAction("BPURPOSE|2") }) { Text("Ubah folder simpan") }
                        Text("Folder: ${state.recvDir}", style = MaterialTheme.typography.bodySmall)
                    } else {
                        Text("Terima MATI", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        item {
            Card {
                Column(Modifier.padding(12.dp)) {
                    Text("Perangkat aktif", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onAction("NET_SCAN") }) { Text("Segarkan") }
                        Button(onClick = { onAction("NET_MANUAL") }) { Text("IP manual") }
                        Button(onClick = { onAction("SCAN_QR") }) { Text("Pindai QR") }
                    }
                    if (state.peers.isEmpty()) {
                        Text("Belum ada perangkat", style = MaterialTheme.typography.bodySmall)
                    } else {
                        state.peers.forEachIndexed { i, p ->
                            Button(onClick = { onAction("NET_PAIR|$i") }, modifier = Modifier.fillMaxWidth()) { Text(p) }
                        }
                    }
                }
            }
        }
        if (state.targets.isNotEmpty()) {
            item {
                Card {
                    Column(Modifier.padding(12.dp)) {
                        Text("Kirim", style = MaterialTheme.typography.titleSmall)
                        state.targets.forEachIndexed { i, t ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                androidx.compose.material3.Checkbox(checked = t.on, onCheckedChange = { onAction("NET_TSEL|$i") })
                                Text(t.name, modifier = Modifier.weight(1f))
                                Text(if (t.state == 2) "Selesai" else if (t.state == 3) "Gagal" else "", style = MaterialTheme.typography.labelSmall)
                                Button(onClick = { onAction("NET_DISCONNECT|$i") }) { Text("x") }
                            }
                        }
                        Button(onClick = { onAction("BPURPOSE|1") }) { Text("+ File / folder") }
                        if (state.sendList.isNotEmpty()) {
                            state.sendList.take(6).forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
                        }
                        if (!state.netProgress.busy) {
                            Button(onClick = { onAction("NET_SEND") }, enabled = state.sendList.isNotEmpty() && state.targets.any { it.on }) { Text("KIRIM SEKARANG") }
                            if (state.targets.any { it.state == 3 }) {
                                Button(onClick = { onAction("NET_RETRY") }) { Text("Ulangi yang gagal") }
                            }
                            Button(onClick = { onAction("NET_HISTORY") }) { Text("Riwayat") }
                        } else {
                            Button(onClick = { onAction("NET_CANCEL") }) { Text("BATALKAN") }
                        }
                    }
                }
            }
        }
        if (state.netProgress.busy || state.recvProgress.busy) {
            item {
                Card {
                    Column(Modifier.padding(12.dp)) {
                        Text("Progress", style = MaterialTheme.typography.titleSmall)
                        val p = if (state.netProgress.busy) state.netProgress else state.recvProgress
                        Text("${p.done}/${p.total} - ${p.current}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}