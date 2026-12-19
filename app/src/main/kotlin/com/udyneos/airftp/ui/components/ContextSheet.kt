package com.udyneos.airftp.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContextSheet(
    title: String,
    items: List<String>,
    onDismiss: () -> Unit,
    onItemClick: (Int) -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(title, style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
            items.forEachIndexed { i, label ->
                Text(
                    label,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onItemClick(i) }
                        .padding(vertical = 12.dp)
                )
            }
        }
    }
}