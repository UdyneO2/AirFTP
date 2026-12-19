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
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
fun ApkBackupScreen(state: UiState, onAction: (String) -> Unit, modifier: Modifier = Modifier) {
    var xapk by remember { mutableStateOf(true) }
    var withObb by remember { mutableStateOf(false) }
    var withData by remember { mutableStateOf(false) }

    Column(modifier.fillMaxSize()) {
        TopAppBar(title = { Text("Backup APK") }, navigationIcon = {
            Button(onClick = { onAction("APK|CLOSE") }) { Text("Kembali") }
        })
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Format XAPK", modifier = Modifier.weight(1f))
                Switch(checked = xapk, onCheckedChange = { xapk = it })
            }
            if (xapk) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Sertakan OBB", modifier = Modifier.weight(1f))
                    Checkbox(checked = withObb, onCheckedChange = { withObb = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Sertakan DATA", modifier = Modifier.weight(1f))
                    Checkbox(checked = withData, onCheckedChange = { withData = it })
                }
            }
            Text("Tujuan: ${state.xapkDir}", style = MaterialTheme.typography.bodySmall)
            Button(onClick = { onAction("BPURPOSE|5") }) { Text("Ubah folder tujuan") }
            OutlinedTextField(
                value = state.apkFilter,
                onValueChange = { onAction("APK|FIND|$it") },
                label = { Text("Cari aplikasi") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onAction("APK|SYS|${if (state.apkSystem) "0" else "1"}") }) {
                    Text(if (state.apkSystem) "Sembunyikan sistem" else "Tampilkan sistem")
                }
                Button(onClick = { onAction("APK|REF") }) { Text("Segarkan") }
                Button(onClick = {
                    val all = state.apkEntries.indices.joinToString(",")
                    onAction("APK|SEL|$all")
                }) { Text("Pilih semua") }
            }
            if (state.apkProgress.busy) {
                Card {
                    Column(Modifier.padding(8.dp)) {
                        Text("Progress: ${state.apkProgress.done}/${state.apkProgress.total}")
                        Text(state.apkProgress.current, style = MaterialTheme.typography.bodySmall)
                        Button(onClick = { onAction("APK_CANCEL") }) { Text("BATALKAN") }
                    }
                }
            }
            LazyColumn(Modifier.weight(1f)) {
                itemsIndexed(state.apkEntries) { i, app ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = state.apkSelection.contains(i),
                            onCheckedChange = { onAction("APK|SEL|$i") }
                        )
                        Column(Modifier.weight(1f)) {
                            Text(app.label)
                            Text("${app.pkg}  v${app.version}  ${app.size}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            val selectedSize = state.apkSelection.mapNotNull { state.apkEntries.getOrNull(it) }.sumOf { it.size }
            Button(
                onClick = {
                    val indices = state.apkSelection.sorted().joinToString(",")
                    val flags = (if (withObb) 1 else 0) or (if (withData) 2 else 0)
                    onAction("APK_GO|${if (xapk) "1" else "0"}|$flags|$indices")
                },
                enabled = state.apkSelection.isNotEmpty()
            ) {
                Text("Backup ${state.apkSelection.size} aplikasi (${selectedSize} byte)")
            }
        }
    }
}