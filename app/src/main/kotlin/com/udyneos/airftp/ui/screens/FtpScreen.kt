package com.udyneos.airftp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.udyneos.airftp.ui.UiState

@Composable
fun FtpScreen(state: UiState, onAction: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PaneCard(state.leftPane, 0, onAction, Modifier.weight(1f))
            PaneCard(state.rightPane, 1, onAction, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onAction("FP_XFER|0|0|${state.leftPane.selection.sorted().joinToString(",")}") },
                enabled = state.leftPane.selection.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) { Text("Kiri >> Kanan") }
            Button(
                onClick = { onAction("FP_XFER|1|0|${state.rightPane.selection.sorted().joinToString(",")}") },
                enabled = state.rightPane.selection.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) { Text("Kiri << Kanan") }
        }
        if (state.ftpProgress.busy) {
            Card {
                Column(Modifier.padding(8.dp)) {
                    Text("Progress: ${state.ftpProgress.done}/${state.ftpProgress.total}")
                    Text(state.ftpProgress.current, style = MaterialTheme.typography.bodySmall)
                    Button(onClick = { onAction("FTP_CANCEL") }) { Text("BATALKAN") }
                }
            }
        }
    }
}

@Composable
private fun PaneCard(pane: com.udyneos.airftp.ui.PaneState, idx: Int, onAction: (String) -> Unit, modifier: Modifier) {
    Card(modifier) {
        Column(Modifier.padding(8.dp)) {
            Text(pane.path, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            if (pane.error.isNotEmpty()) Text(pane.error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            LazyColumn(Modifier.height(200.dp)) {
                itemsIndexed(pane.entries) { i, e ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = pane.selection.contains(i),
                            onCheckedChange = { onAction("FP|$idx|SEL|$i") }
                        )
                        Text(e.name, modifier = Modifier.padding(start = 4.dp), maxLines = 1)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Button(onClick = { onAction("FP|$idx|UP") }) { Text("Naik") }
                Button(onClick = { onAction("FP|$idx|REF") }) { Text("Segarkan") }
            }
        }
    }
}