package com.udyneos.airftp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.udyneos.airftp.ui.UiState

@Composable
fun SettingsScreen(state: UiState, onAction: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card {
            Column(Modifier.padding(12.dp)) {
                Text("Tampilan", style = MaterialTheme.typography.titleSmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Tema gelap", modifier = Modifier.weight(1f))
                    Switch(checked = state.dark, onCheckedChange = { onAction("SET|theme|${if (it) "1" else "0"}") })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Tampilkan file tersembunyi", modifier = Modifier.weight(1f))
                    Switch(checked = state.showHidden, onCheckedChange = { onAction("SET|hidden|${if (it) "1" else "0"}") })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Gunakan tempat sampah", modifier = Modifier.weight(1f))
                    Switch(checked = state.trashEnabled, onCheckedChange = { onAction("SET|trash|${if (it) "1" else "0"}") })
                }
            }
        }
        Card {
            Column(Modifier.padding(12.dp)) {
                Text("Shizuku", style = MaterialTheme.typography.titleSmall)
                Text(if (state.shizukuOk) "Terhubung" else "Belum terhubung", style = MaterialTheme.typography.bodySmall)
                if (!state.shizukuOk) {
                    TextButton(onClick = { onAction("CONNECT") }) { Text("Hubungkan") }
                    TextButton(onClick = { onAction("LEGACY") }) { Text("Shizuku Legacy") }
                }
            }
        }
        Card {
            Column(Modifier.padding(12.dp)) {
                Text("Pembaruan", style = MaterialTheme.typography.titleSmall)
                TextButton(onClick = { onAction("UPD_CHECK") }) { Text("Cek pembaruan") }
            }
        }
    }
}