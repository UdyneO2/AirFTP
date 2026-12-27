package com.udyneos.airftp.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.udyneos.airftp.ui.AirFtpActions
import com.udyneos.airftp.ui.AirFtpUiState
import com.udyneos.airftp.ui.components.AirCard
import com.udyneos.airftp.ui.components.EmptyStateView
import com.udyneos.airftp.ui.components.FormatUtils
import com.udyneos.airftp.ui.components.IconChipButton
import com.udyneos.airftp.ui.components.MetricText
import com.udyneos.airftp.ui.components.PressableCardButton
import com.udyneos.airftp.ui.components.QrDisplayDialog
import com.udyneos.airftp.ui.components.SectionHeader
import com.udyneos.airftp.ui.components.StatusPill
import com.udyneos.airftp.ui.icons.AppIcons
import com.udyneos.airftp.ui.theme.AirFtpTheme
import com.udyneos.airftp.ui.theme.MotionTokens
import com.udyneos.airftp.ui.theme.monoTabular
import com.udyneos.airftp.ui.theme.tabular

@Composable
fun HomeScreen(
    state: AirFtpUiState,
    actions: AirFtpActions,
    onOpenTransfers: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AirFtpTheme.colors
    var showQr by remember { mutableStateOf(false) }

    if (showQr && state.listenAddr.isNotEmpty()) {
        QrDisplayDialog(
            address = state.listenAddr,
            pin = state.listenPin,
            onCopy = { actions.onCopyText(state.listenAddr, "Alamat disalin") },
            onDismiss = { showQr = false }
        )
    }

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
        // Header
        item(key = "home_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "AirFTP",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = state.devName,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconChipButton(
                        icon = if (state.dark) AppIcons.Sun else AppIcons.Moon,
                        contentDescription = if (state.dark) "Mode Terang" else "Mode Gelap",
                        onClick = { actions.dispatch("SET|theme|${if (state.dark) 0 else 1}") },
                        tint = if (state.dark) colors.warning else colors.textPrimary,
                        containerColor = if (state.dark) colors.warningSoft else colors.surfaceSubtle
                    )
                    IconChipButton(
                        icon = AppIcons.Scan,
                        contentDescription = "Pindai QR",
                        onClick = { actions.dispatch("SCAN_QR") },
                        tint = colors.primary,
                        containerColor = colors.primarySoft,
                        borderColor = colors.primary.copy(alpha = 0.2f)
                    )
                    IconChipButton(
                        icon = AppIcons.TransferQueue,
                        contentDescription = "Aktivitas transfer",
                        onClick = onOpenTransfers,
                        tint = if (state.activeTransfers.isNotEmpty()) colors.warning else colors.textPrimary,
                        containerColor = if (state.activeTransfers.isNotEmpty()) colors.warningSoft else colors.surfaceSubtle
                    )
                }
            }
        }

        // Shizuku banner when unavailable
        item(key = "shizuku_banner") {
            AnimatedVisibility(visible = !state.shizukuOk) {
                AirCard(
                    backgroundColor = if (state.shizukuFailed) colors.dangerSoft else colors.warningSoft,
                    borderColor = (if (state.shizukuFailed) colors.danger else colors.warning).copy(alpha = 0.35f),
                    elevation = 0.dp
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Warning,
                            contentDescription = null,
                            tint = if (state.shizukuFailed) colors.danger else colors.warning,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (state.shizukuFailed) "Shizuku belum terhubung" else "Menyiapkan akses file",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = state.shizukuMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PressableCardButton(
                            onClick = { actions.dispatch("CONNECT") },
                            modifier = Modifier.weight(1f),
                            containerColor = colors.surface,
                            contentColor = colors.textPrimary,
                            borderColor = colors.border,
                            radius = MotionTokens.CompactRadius
                        ) {
                            Text("Sambungkan", style = MaterialTheme.typography.labelLarge)
                        }
                        PressableCardButton(
                            onClick = { actions.dispatch("LEGACY") },
                            modifier = Modifier.weight(1f),
                            containerColor = colors.surface,
                            contentColor = colors.textPrimary,
                            borderColor = colors.border,
                            radius = MotionTokens.CompactRadius
                        ) {
                            Text("Mode Biasa", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Hero Wi-Fi P2P Listener Control Card
        item(key = "hero_control") {
            AirCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(MotionTokens.CompactRadius))
                                .background(if (state.listening) colors.successSoft else colors.primarySoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.WifiAir,
                                contentDescription = null,
                                tint = if (state.listening) colors.success else colors.primary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Penerima Wi-Fi",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (state.listening) "Siap menerima file" else "Mode siaga",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                    StatusPill(
                        label = if (state.listening) "Aktif" else "Berhenti",
                        active = state.listening,
                        accentColor = if (state.listening) colors.success else colors.textTertiary,
                        softBackground = if (state.listening) colors.successSoft else colors.surfaceSubtle
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Address + PIN panel
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(MotionTokens.InnerRadius))
                        .background(colors.surfaceSubtle)
                        .border(MotionTokens.BorderWidth, colors.border, RoundedCornerShape(MotionTokens.InnerRadius))
                        .padding(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (state.listening && state.listenAddr.isNotEmpty()) state.listenAddr else "Belum aktif",
                            style = MaterialTheme.typography.headlineSmall.monoTabular(),
                            color = if (state.listening) colors.primary else colors.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (state.listening && state.listenPin.isNotEmpty()) "PIN ${state.listenPin}" else "Tekan Mulai untuk membuat alamat & PIN",
                                style = MaterialTheme.typography.bodySmall.monoTabular(),
                                color = colors.textSecondary
                            )
                            if (state.listening && state.listenAddr.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    IconChipButton(
                                        icon = AppIcons.Copy,
                                        contentDescription = "Salin alamat",
                                        onClick = { actions.onCopyText(state.listenAddr, "Alamat disalin") },
                                        tint = colors.primary,
                                        containerColor = colors.surface
                                    )
                                    IconChipButton(
                                        icon = AppIcons.QrCode,
                                        contentDescription = "Tampilkan QR",
                                        onClick = { showQr = true },
                                        tint = colors.primary,
                                        containerColor = colors.surface
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                PressableCardButton(
                    onClick = {
                        actions.dispatch(if (state.listening) "NET_STOP" else "NET_LISTEN")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = if (state.listening) colors.danger else colors.primary,
                    contentColor = if (state.listening) colors.surface else colors.onPrimary
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(AppIcons.Power, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (state.listening) "Hentikan Penerima" else "Mulai Penerima",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Izinkan jelajah remote",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Perangkat terhubung bisa buka folder Dual-Pane",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = state.allowBrowse,
                        onCheckedChange = { on -> actions.dispatch("RX_BROWSE|${if (on) 1 else 0}") }
                    )
                }
            }
        }

        // Stats & Shared Folder Card
        item(key = "stats_card") {
            AirCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MetricText(
                        value = FormatUtils.speed(state.primarySpeedBps),
                        label = "Kecepatan",
                        valueColor = if (state.primarySpeedBps > 0) colors.primary else colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricText(
                        value = "${state.targets.size}",
                        label = "Terhubung",
                        valueColor = if (state.targets.isNotEmpty()) colors.success else colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricText(
                        value = "${state.sendList.size}",
                        label = "Siap Kirim",
                        modifier = Modifier.weight(1f)
                    )
                }
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = colors.border
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(MotionTokens.CompactRadius))
                        .clickable { actions.dispatch("BPURPOSE|2") }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Folder,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Folder Terima",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary
                        )
                        Text(
                            text = state.recvDir,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = AppIcons.ChevronRight,
                        contentDescription = null,
                        tint = colors.textTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Send queue actions
        item(key = "send_queue_header") {
            SectionHeader(
                title = "Antrean Kirim (${state.sendList.size})",
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "+ File",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { actions.dispatch("BPURPOSE|1") }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                        if (state.sendList.isNotEmpty()) {
                            Text(
                                text = "Bersihkan",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.danger,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { actions.dispatch("NET_CLEAR") }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            )
        }

        if (state.sendList.isNotEmpty()) {
            item(key = "send_queue_card") {
                AirCard {
                    state.sendList.take(5).forEachIndexed { idx, file ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = file.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = FormatUtils.bytes(file.size),
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = colors.textSecondary
                            )
                        }
                        if (idx < state.sendList.take(5).lastIndex) {
                            HorizontalDivider(color = colors.border.copy(alpha = 0.6f))
                        }
                    }
                    if (state.sendList.size > 5) {
                        Text(
                            text = "+${state.sendList.size - 5} file lainnya",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    PressableCardButton(
                        onClick = { actions.dispatch("NET_SEND") },
                        enabled = state.targets.any { it.selected },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(AppIcons.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (state.targets.any { it.selected }) "Kirim Sekarang" else "Pilih perangkat tujuan dulu",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        // Connected Targets
        if (state.targets.isNotEmpty()) {
            item(key = "targets_header") {
                SectionHeader(title = "Perangkat Terhubung")
            }
            items(
                items = state.targets,
                key = { "target_${it.index}_${it.name}" }
            ) { target ->
                val stateLabel = when (target.state) {
                    1 -> "Mengirim"
                    2 -> "Selesai"
                    3 -> "Gagal"
                    else -> if (target.isActive) "Aktif" else "Siap"
                }
                val stateColor = when (target.state) {
                    1 -> colors.warning
                    2 -> colors.success
                    3 -> colors.danger
                    else -> if (target.isActive) colors.primary else colors.textSecondary
                }
                AirCard(
                    modifier = Modifier.animateItem(),
                    radius = MotionTokens.InnerRadius,
                    elevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Checkbox(
                            checked = target.selected,
                            onCheckedChange = { actions.dispatch("NET_TSEL|${target.index}") }
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { actions.dispatch("NET_ACTIVE|${target.index}") }
                        ) {
                            Text(
                                text = target.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = stateColor
                            )
                        }
                        IconChipButton(
                            icon = AppIcons.Close,
                            contentDescription = "Putuskan",
                            onClick = { actions.dispatch("NET_DISCONNECT|${target.index}") },
                            tint = colors.danger,
                            containerColor = colors.dangerSoft,
                            borderColor = colors.danger.copy(alpha = 0.2f)
                        )
                    }
                }
            }
        }

        // Nearby Peers
        item(key = "peers_header") {
            SectionHeader(
                title = "Perangkat di Jaringan",
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Manual",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { actions.dispatch("NET_MANUAL") }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                        Text(
                            text = "Pindai",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { actions.dispatch("NET_SCAN") }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            )
        }

        if (!state.netPermOk) {
            item(key = "net_perm") {
                AirCard(
                    backgroundColor = colors.warningSoft,
                    borderColor = colors.warning.copy(alpha = 0.3f),
                    elevation = 0.dp
                ) {
                    Text(
                        text = state.netPermMsg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    PressableCardButton(
                        onClick = { actions.dispatch("NET_PERM") },
                        containerColor = colors.surface,
                        contentColor = colors.textPrimary,
                        borderColor = colors.border,
                        radius = MotionTokens.CompactRadius
                    ) {
                        Text("Berikan Izin Wi-Fi", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        if (state.peers.isEmpty()) {
            item(key = "peers_empty") {
                AirCard(elevation = 0.dp) {
                    EmptyStateView(
                        icon = AppIcons.Devices,
                        title = "Belum ada perangkat ditemukan",
                        subtitle = "Pastikan perangkat berada di Wi-Fi yang sama, lalu tekan Pindai atau masukkan IP manual."
                    )
                }
            }
        } else {
            itemsIndexed(
                items = state.peers,
                key = { idx, name -> "peer_${idx}_$name" }
            ) { idx, name ->
                AirCard(
                    modifier = Modifier.animateItem(),
                    radius = MotionTokens.InnerRadius,
                    elevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(MotionTokens.CompactRadius))
                                .background(colors.primarySoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.Devices,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        PressableCardButton(
                            onClick = { actions.dispatch("NET_PAIR|$idx") },
                            containerColor = colors.primarySoft,
                            contentColor = colors.primary,
                            radius = MotionTokens.CompactRadius
                        ) {
                            Text("Sambung", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}
