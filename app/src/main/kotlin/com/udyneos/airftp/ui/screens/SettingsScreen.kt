package com.udyneos.airftp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.udyneos.airftp.ui.components.StatusPill
import com.udyneos.airftp.ui.components.ThemedIconBadge
import com.udyneos.airftp.ui.icons.AppIcons
import com.udyneos.airftp.ui.theme.AirFtpTheme
import com.udyneos.airftp.ui.theme.MotionTokens
import com.udyneos.airftp.ui.theme.themeDisplayName

@Composable
fun SettingsScreen(
    state: AirFtpUiState,
    actions: AirFtpActions,
    modifier: Modifier = Modifier
) {
    val colors = AirFtpTheme.colors
    val layout = AirFtpTheme.layout

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = MotionTokens.ScreenPadding,
            end = MotionTokens.ScreenPadding,
            top = 12.dp,
            bottom = 104.dp
        ),
        verticalArrangement = Arrangement.spacedBy(layout.sectionGap)
    ) {
        item(key = "set_header") {
            Text(
                text = "Pengaturan",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
        }

        // Theme, Layout & Live Preview
        item(key = "set_appearance") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = "Tampilan & Tema")
                AirCard {
                    // Live preview mini-card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(layout.innerRadius))
                            .background(colors.background)
                            .border(layout.borderWidth, colors.border, RoundedCornerShape(layout.innerRadius))
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Pratinjau",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textPrimary
                                )
                                StatusPill(
                                    label = "Aktif",
                                    active = true,
                                    accentColor = colors.success,
                                    softBackground = colors.successSoft
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(MotionTokens.CompactRadius))
                                    .background(colors.surface)
                                    .border(layout.borderWidth, colors.border, RoundedCornerShape(layout.compactRadius))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ThemedIconBadge(
                                        icon = AppIcons.WifiAir,
                                        contentDescription = null,
                                        accentColor = colors.primary,
                                        softBackground = colors.primarySoft
                                    )
                                    Column {
                                        Text(
                                            text = themeDisplayName(state.themeStyle),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = if (state.compactLayout) "Layout Padat" else "Layout Lega",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(layout.buttonRadius))
                                        .background(colors.primary)
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "Tombol",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Gaya Tema",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val themeOptions = listOf(
                        "modern" to "Modern",
                        "material_you" to "Material You",
                        "liquid_glass" to "Liquid Glass",
                        "oneui" to "One UI",
                        "ios" to "iOS",
                        "xiaomi" to "Xiaomi"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        themeOptions.forEach { (key, label) ->
                            FilterChip(
                                selected = state.themeStyle == key,
                                onClick = { actions.dispatch("THEME|$key") },
                                label = { Text(label) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Kerapatan Layout",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !state.compactLayout,
                            onClick = { actions.dispatch("SET|compact|0") },
                            label = { Text("Lega") }
                        )
                        FilterChip(
                            selected = state.compactLayout,
                            onClick = { actions.dispatch("SET|compact|1") },
                            label = { Text("Padat") }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = colors.border)

                    SettingsToggleRow(
                        icon = AppIcons.Moon,
                        accentColor = colors.warning,
                        title = "Mode Gelap",
                        subtitle = "Tema gelap",
                        checked = state.dark,
                        onCheckedChange = { actions.dispatch("SET|theme|${if (it) 1 else 0}") }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = colors.border)
                    SettingsToggleRow(
                        icon = AppIcons.Eye,
                        accentColor = colors.success,
                        title = "Efek Blur & Transparan",
                        subtitle = "Matikan jika terasa berat di perangkat",
                        checked = state.blurEnabled,
                        onCheckedChange = { actions.dispatch("SET|blur|${if (it) 1 else 0}") }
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
                        accentColor = colors.success,
                        title = "Izinkan Jelajah Remote",
                        subtitle = "Akses folder dari perangkat lain",
                        checked = state.allowBrowse,
                        onCheckedChange = { actions.dispatch("RX_BROWSE|${if (it) 1 else 0}") }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = colors.border)
                    SettingsToggleRow(
                        icon = AppIcons.FileApk,
                        accentColor = colors.warning,
                        title = "Pasang APK lewat Shizuku",
                        subtitle = "Pasang tanpa dialog sistem",
                        checked = state.instShizuku,
                        onCheckedChange = { actions.dispatch("SET|inst|${if (it) 1 else 0}") }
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
                        title = "File Tersembunyi",
                        subtitle = "Tampilkan nama berawalan titik",
                        checked = state.showHidden,
                        onCheckedChange = { actions.dispatch("SET|hidden|${if (it) 1 else 0}") }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = colors.border)
                    SettingsToggleRow(
                        icon = AppIcons.Trash,
                        accentColor = colors.danger,
                        title = "Tempat Sampah",
                        subtitle = "Simpan item terhapus ke .Sampah",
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
                        subtitle = "Cek saat aplikasi dibuka",
                        checked = state.autoUpdate,
                        onCheckedChange = { actions.dispatch("SET|autoupd|${if (it) 1 else 0}") }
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
    onCheckedChange: (Boolean) -> Unit,
    accentColor: Color = AirFtpTheme.colors.primary
) {
    val colors = AirFtpTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ThemedIconBadge(icon = icon, contentDescription = null, accentColor = accentColor)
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
    onClick: () -> Unit,
    accentColor: Color = AirFtpTheme.colors.primary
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
        ThemedIconBadge(icon = icon, contentDescription = null, accentColor = accentColor)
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
