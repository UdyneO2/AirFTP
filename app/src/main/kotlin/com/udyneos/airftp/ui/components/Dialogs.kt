package com.udyneos.airftp.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.udyneos.airftp.ui.AirFtpActions
import com.udyneos.airftp.ui.ConfirmPromptState
import com.udyneos.airftp.ui.PreviewState
import com.udyneos.airftp.ui.TextPromptState
import com.udyneos.airftp.ui.icons.AppIcons
import com.udyneos.airftp.ui.theme.AirFtpTheme
import com.udyneos.airftp.ui.theme.MotionTokens
import com.udyneos.airftp.ui.theme.monoTabular

@Composable
fun TextPromptDialog(
    prompt: TextPromptState,
    onDismiss: () -> Unit
) {
    val colors = AirFtpTheme.colors
    var value by remember(prompt) { mutableStateOf(prompt.initial) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(MotionTokens.OuterRadius),
        title = {
            Text(
                text = prompt.title,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary
            )
        },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                placeholder = { Text(prompt.hint) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (prompt.numeric) KeyboardType.Number else KeyboardType.Text
                ),
                shape = RoundedCornerShape(MotionTokens.CompactRadius),
                modifier = Modifier.fillMaxWidth()
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = colors.textSecondary)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = value.trim()
                    onDismiss()
                    prompt.onConfirm(trimmed)
                }
            ) {
                Text("Simpan", color = colors.primary, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
fun ConfirmPromptDialog(
    prompt: ConfirmPromptState,
    onDismiss: () -> Unit
) {
    val colors = AirFtpTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(MotionTokens.OuterRadius),
        title = {
            Text(
                text = prompt.title,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary
            )
        },
        text = {
            Text(
                text = prompt.message,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textSecondary
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = colors.textSecondary)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    prompt.onConfirm()
                }
            ) {
                Text(
                    text = prompt.positiveLabel,
                    color = if (prompt.isDanger) colors.danger else colors.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    )
}

@Composable
fun QrDisplayDialog(
    address: String,
    pin: String,
    onCopy: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AirFtpTheme.colors
    val payload = remember(address, pin) {
        val sep = address.lastIndexOf(':')
        if (pin.isNotEmpty() && sep > 0) {
            val host = address.substring(0, sep)
            val port = address.substring(sep + 1)
            "airftp://pair?h=$host&p=$port&pin=$pin"
        } else address
    }

    Dialog(onDismissRequest = onDismiss) {
        AirCard(
            radius = MotionTokens.OuterRadius,
            backgroundColor = colors.surface
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Pindai untuk Terhubung",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary
                )
                QrCodeImage(payload = payload, size = 216.dp)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = address,
                        style = MaterialTheme.typography.titleMedium.monoTabular(),
                        color = colors.primary
                    )
                    if (pin.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "PIN $pin",
                            style = MaterialTheme.typography.bodyMedium.monoTabular(),
                            color = colors.textSecondary
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PressableCardButton(
                        onClick = onCopy,
                        modifier = Modifier.weight(1f),
                        containerColor = colors.primarySoft,
                        contentColor = colors.primary
                    ) {
                        Text("Salin Alamat", style = MaterialTheme.typography.labelLarge)
                    }
                    PressableCardButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        containerColor = colors.surfaceSubtle,
                        contentColor = colors.textPrimary,
                        borderColor = colors.border
                    ) {
                        Text("Tutup", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
fun ImagePreviewDialog(
    preview: PreviewState,
    actions: AirFtpActions
) {
    if (!preview.open) return
    val colors = AirFtpTheme.colors

    Dialog(onDismissRequest = { actions.dispatch("PV|CLOSE") }) {
        AirCard(
            radius = MotionTokens.OuterRadius,
            backgroundColor = colors.surface
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = preview.name.ifEmpty { "Pratinjau" },
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1
                    )
                    if (preview.count > 0) {
                        Text(
                            text = "${preview.index + 1} / ${preview.count}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                }
                IconChipButton(
                    icon = AppIcons.Close,
                    contentDescription = "Tutup",
                    onClick = { actions.dispatch("PV|CLOSE") }
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 380.dp)
                    .clip(RoundedCornerShape(MotionTokens.InnerRadius))
                    .background(colors.surfaceSubtle)
                    .border(MotionTokens.BorderWidth, colors.border, RoundedCornerShape(MotionTokens.InnerRadius)),
                contentAlignment = Alignment.Center
            ) {
                if (preview.bitmap != null) {
                    Image(
                        bitmap = preview.bitmap.asImageBitmap(),
                        contentDescription = preview.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().padding(4.dp)
                    )
                } else {
                    Text(
                        text = preview.message.ifEmpty { "Memuat gambar..." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }
            if (preview.count > 1) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PressableCardButton(
                        onClick = { actions.dispatch("PV|PREV") },
                        modifier = Modifier.weight(1f),
                        containerColor = colors.surfaceSubtle,
                        contentColor = colors.textPrimary,
                        borderColor = colors.border
                    ) {
                        Text("Sebelumnya", style = MaterialTheme.typography.labelLarge)
                    }
                    PressableCardButton(
                        onClick = { actions.dispatch("PV|NEXT") },
                        modifier = Modifier.weight(1f),
                        containerColor = colors.primarySoft,
                        contentColor = colors.primary
                    ) {
                        Text("Berikutnya", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
