package com.udyneos.airftp.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.udyneos.airftp.BuildConfig
import com.udyneos.airftp.ui.AirFtpActions
import com.udyneos.airftp.ui.AirFtpUiState
import com.udyneos.airftp.ui.components.AirCard
import com.udyneos.airftp.ui.components.PressableCardButton
import com.udyneos.airftp.ui.components.SectionHeader
import com.udyneos.airftp.ui.icons.AppIcons
import com.udyneos.airftp.ui.theme.AirFtpTheme
import com.udyneos.airftp.ui.theme.MotionTokens

@Composable
fun SettingsScreen(
    state: AirFtpUiState,
    actions: AirFtpActions,
    modifier: Modifier = Modifier
) {
    val colors = AirFtpTheme.colors

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = MotionTokens.ScreenPadding,
            end = MotionTokens.ScreenPadding,
            top = 12.dp,
            bottom = 104.dp
        ),
        verticalArrangement = Arrangement.spacedBy(MotionTokens.SectionGap)
    ) {
        item(key = "set_header") {
            Text(
                text = "Pengaturan",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
        }

        // Appearance
        item(key = "set_appearance") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = "Tampilan")
                AirCard {
                    SettingsToggleRow(
                        icon = AppIcons.Eye,
                        title = "Mode Gelap",
                        subtitle = "Gunakan tema gelap Clean Slate",
                        checked = state.dark,
                        onCheckedChange = { actions.dispatch("SET|dark|${if (it) 1 else 0}") }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = colors.border)
                    SettingsActionRow(
                        icon = AppIcons.Info,
                        title = "Bahasa",
                        subtitle = when (state.lang) {
                            "id" -> "Bahasa Indonesia"
                            "en" -> "English"
                            else -> "Ikuti sistem (${state.sysLang})"
                        },
                        onClick = {
                            val next = when (state.lang) {
                                "auto" -> "id"
                                "id" -> "en"
                                else -> "auto"
                            }
                            actions.dispatch("LANG|$next")
                        }
                    )
                }
            }
        }

        // Device & Security
        item(key = "set_device") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = "Perangkat & Keamanan")
                AirCard {
                    SettingsActionRow(
                        icon = AppIcons.Devices,
                        title = "Nama Perangkat",
                        subtitle = state.devName,
                        onClick = { actions.dispatch("SET_NAME") }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = colors.border)
                    SettingsToggleRow(
                        icon = AppIcons.Shield,
                        title = "Izinkan Jelajah Remote",
                        subtitle = "Buka akses folder saat perangkat terhubung",
                        checked = state.allowBrowse,
                        onCheckedChange = { actions.dispatch("RX_BROWSE|${if (it) 1 else 0}") }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = colors.border)
                    SettingsToggleRow(
                        icon = AppIcons.FileApk,
                        title = "Pasang APK lewat Shizuku",
                        subtitle = "Instal otomatis tanpa dialog konfirmasi sistem",
                        checked = state.instShizuku,
                        onCheckedChange = { actions.dispatch("SET|instShizuku|${if (it) 1 else 0}") }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = colors.border)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PressableCardButton(
                            onClick = { actions.dispatch("OPEN_SHIZUKU") },
                            modifier = Modifier.weight(1f),
                            containerColor = colors.surfaceSubtle,
                            contentColor = colors.textPrimary,
                            borderColor = colors.border,
                            radius = MotionTokens.CompactRadius
                        ) {
                            Text("Buka Shizuku", style = MaterialTheme.typography.labelMedium)
                        }
                        PressableCardButton(
                            onClick = { actions.dispatch("CONNECT") },
                            modifier = Modifier.weight(1f),
                            containerColor = colors.primarySoft,
                            contentColor = colors.primary,
                            radius = MotionTokens.CompactRadius
                        ) {
                            Text("Sambung Ulang", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Storage & Files
        item(key = "set_storage") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = "File & Penyimpanan")
                AirCard {
                    SettingsToggleRow(
                        icon = AppIcons.Eye,
                        title = "Tampilkan File Tersembunyi",
                        subtitle = "Tampilkan file dan folder berawalan titik",
                        checked = state.showHidden,
                        onCheckedChange = { actions.dispatch("SET|hidden|${if (it) 1 else 0}") }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = colors.border)
                    SettingsToggleRow(
                        icon = AppIcons.Trash,
                        title = "Gunakan Tempat Sampah",
                        subtitle = "Pindahkan file yang dihapus ke .Sampah",
                        checked = state.useTrash,
                        onCheckedChange = { actions.dispatch("SET|trash|${if (it) 1 else 0}") }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = colors.border)
                    SettingsActionRow(
                        icon = AppIcons.Folder,
                        title = "Folder Terima Wi-Fi",
                        subtitle = state.recvDir,
                        onClick = { actions.dispatch("BPURPOSE|2") }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = colors.border)
                    SettingsActionRow(
                        icon = AppIcons.FileApk,
                        title = "Folder Backup XAPK",
                        subtitle = state.xapkDir,
                        onClick = { actions.dispatch("BPURPOSE|5") }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = colors.border)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PressableCardButton(
                            onClick = { actions.dispatch("TRASH_OPEN") },
                            modifier = Modifier.weight(1f),
                            containerColor = colors.surfaceSubtle,
                            contentColor = colors.textPrimary,
                            borderColor = colors.border,
                            radius = MotionTokens.CompactRadius
                        ) {
                            Text("Buka Sampah", style = MaterialTheme.typography.labelMedium)
                        }
                        PressableCardButton(
                            onClick = { actions.dispatch("TRASH_EMPTY") },
                            modifier = Modifier.weight(1f),
                            containerColor = colors.dangerSoft,
                            contentColor = colors.danger,
                            radius = MotionTokens.CompactRadius
                        ) {
                            Text("Kosongkan", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Updates
        item(key = "set_update") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = "Pembaruan")
                AirCard {
                    SettingsToggleRow(
                        icon = AppIcons.Refresh,
                        title = "Cek Pembaruan Otomatis",
                        subtitle = "Periksa versi baru saat aplikasi dibuka",
                        checked = state.autoUpdate,
                        onCheckedChange = { actions.dispatch("SET|autoUpdate|${if (it) 1 else 0}") }
                    )
                    if (state.updateMsg.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = state.updateMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    PressableCardButton(
                        onClick = { actions.dispatch("UPD_CHECK") },
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = colors.primarySoft,
                        contentColor = colors.primary
                    ) {
                        Text("Cek Pembaruan Sekarang", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "AirFTP v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = AirFtpTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = AirFtpTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(AppIcons.ChevronRight, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(18.dp))
    }
}
