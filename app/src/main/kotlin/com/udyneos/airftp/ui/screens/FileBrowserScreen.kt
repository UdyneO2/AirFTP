package com.udyneos.airftp.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.udyneos.airftp.ui.AirFtpActions
import com.udyneos.airftp.ui.AirFtpUiState
import com.udyneos.airftp.ui.FileItem
import com.udyneos.airftp.ui.PaneState
import com.udyneos.airftp.ui.components.AirCard
import com.udyneos.airftp.ui.components.BreadcrumbBar
import com.udyneos.airftp.ui.components.EmptyStateView
import com.udyneos.airftp.ui.components.FileTypeBadge
import com.udyneos.airftp.ui.components.FormatUtils
import com.udyneos.airftp.ui.components.IconChipButton
import com.udyneos.airftp.ui.components.PressableCardButton
import com.udyneos.airftp.ui.icons.AppIcons
import com.udyneos.airftp.ui.theme.AirFtpTheme
import com.udyneos.airftp.ui.theme.MotionTokens
import com.udyneos.airftp.ui.theme.tabular

@Composable
fun FileBrowserScreen(
    state: AirFtpUiState,
    actions: AirFtpActions,
    modifier: Modifier = Modifier
) {
    val colors = AirFtpTheme.colors
    var dualMode by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = MotionTokens.ScreenPadding)
            .padding(top = 12.dp)
    ) {
        // Header + Mode switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "File",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(MotionTokens.CompactRadius))
                    .background(colors.surfaceSubtle)
                    .border(MotionTokens.BorderWidth, colors.border, RoundedCornerShape(MotionTokens.CompactRadius))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                SegmentChip(
                    label = "Lokal",
                    selected = !dualMode,
                    onClick = { dualMode = false }
                )
                SegmentChip(
                    label = "Dual-Pane",
                    selected = dualMode,
                    onClick = { dualMode = true }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (!dualMode) {
            LocalFileManagerView(state = state, actions = actions)
        } else {
            DualPaneView(state = state, actions = actions)
        }
    }
}

@Composable
private fun SegmentChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = AirFtpTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) colors.surface else colors.surfaceSubtle)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.primary else colors.textSecondary,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun LocalFileManagerView(
    state: AirFtpUiState,
    actions: AirFtpActions
) {
    val colors = AirFtpTheme.colors

    Column(modifier = Modifier.fillMaxSize()) {
        // Quick action bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconChipButton(
                icon = AppIcons.ArrowUp,
                contentDescription = "Naik folder",
                onClick = { actions.dispatch("FM|UP") }
            )
            IconChipButton(
                icon = AppIcons.FolderPlus,
                contentDescription = "Folder baru",
                onClick = { actions.dispatch("FM|NEW") }
            )
            IconChipButton(
                icon = AppIcons.Search,
                contentDescription = "Cari file",
                onClick = { actions.dispatch("FM|FIND") },
                tint = if (state.fmFilter.isNotEmpty()) colors.primary else colors.textPrimary,
                containerColor = if (state.fmFilter.isNotEmpty()) colors.primarySoft else colors.surfaceSubtle
            )
            IconChipButton(
                icon = AppIcons.Sort,
                contentDescription = "Urutkan",
                onClick = { actions.dispatch("FM|SORT|${(state.fmSort + 1) % 3}") }
            )
            IconChipButton(
                icon = AppIcons.Refresh,
                contentDescription = "Muat ulang",
                onClick = { actions.dispatch("FM|REF") }
            )
            if (state.clipCount > 0) {
                PressableCardButton(
                    onClick = { actions.dispatch("FM|PASTE") },
                    containerColor = colors.primarySoft,
                    contentColor = colors.primary,
                    radius = MotionTokens.CompactRadius,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Tempel (${state.clipCount})", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (state.fmFilter.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.primarySoft)
                    .clickable { actions.dispatch("FM|FINDX") }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Filter: ${state.fmFilter}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.primary
                )
                Icon(AppIcons.Close, contentDescription = "Hapus filter", tint = colors.primary, modifier = Modifier.size(14.dp))
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        BreadcrumbBar(
            path = state.fmPath,
            onNavigate = { path -> actions.dispatch("FM|GO|$path") }
        )

        if (state.fmError.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            AirCard(
                backgroundColor = colors.dangerSoft,
                borderColor = colors.danger.copy(alpha = 0.3f),
                radius = MotionTokens.InnerRadius,
                elevation = 0.dp
            ) {
                Text(state.fmError, style = MaterialTheme.typography.bodySmall, color = colors.danger)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (state.fmEntries.isEmpty()) {
            EmptyStateView(
                icon = AppIcons.Folder,
                title = "Folder kosong",
                subtitle = if (state.fmFilter.isNotEmpty()) "Tidak ada item cocok dengan filter." else "Belum ada file di lokasi ini."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(
                    items = state.fmEntries,
                    key = { "${it.isDir}_${it.name}_${it.index}" }
                ) { item ->
                    FileRowItem(
                        item = item,
                        onOpen = {
                            if (item.isDir) actions.dispatch("FM|OPEN|${item.index}")
                            else actions.dispatch("FM|VIEW|${item.index}")
                        },
                        onAction = { op -> actions.dispatch("FM|$op|${item.index}") },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

@Composable
private fun FileRowItem(
    item: FileItem,
    onOpen: () -> Unit,
    onAction: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AirFtpTheme.colors
    var menuOpen by remember { mutableStateOf(false) }
    val subtitle = buildString {
        if (!item.isDir) append(FormatUtils.bytes(item.size))
        else append("Folder")
        val d = FormatUtils.date(item.mtime)
        if (d.isNotEmpty()) {
            append(" · ")
            append(d)
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(MotionTokens.InnerRadius))
            .background(colors.surface)
            .border(MotionTokens.BorderWidth, colors.border, RoundedCornerShape(MotionTokens.InnerRadius))
            .clickable(onClick = onOpen)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FileTypeBadge(name = item.name, isDir = item.isDir)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = colors.textSecondary,
                maxLines = 1
            )
        }
        Box {
            IconChipButton(
                icon = AppIcons.MoreVert,
                contentDescription = "Aksi item",
                onClick = { menuOpen = true },
                containerColor = colors.surfaceSubtle,
                borderColor = colors.border
            )
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false }
            ) {
                DropdownMenuItem(text = { Text("Salin") }, onClick = { menuOpen = false; onAction("COPY") })
                DropdownMenuItem(text = { Text("Potong") }, onClick = { menuOpen = false; onAction("CUT") })
                DropdownMenuItem(text = { Text("Ganti Nama") }, onClick = { menuOpen = false; onAction("REN") })
                DropdownMenuItem(text = { Text("Kirim Wi-Fi") }, onClick = { menuOpen = false; onAction("SEND") })
                if (!item.isDir) {
                    DropdownMenuItem(text = { Text("Bagikan") }, onClick = { menuOpen = false; onAction("SHARE") })
                }
                DropdownMenuItem(text = { Text("Properti") }, onClick = { menuOpen = false; onAction("PROP") })
                DropdownMenuItem(
                    text = { Text("Hapus", color = colors.danger) },
                    onClick = { menuOpen = false; onAction("DEL") }
                )
            }
        }
    }
}

@Composable
private fun DualPaneView(
    state: AirFtpUiState,
    actions: AirFtpActions
) {
    val isWide = LocalConfiguration.current.screenWidthDp >= 720
    var activePane by remember { mutableStateOf(0) }

    if (isWide) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PaneCard(paneIdx = 0, pane = state.paneLeft, actions = actions, modifier = Modifier.weight(1f))
            PaneCard(paneIdx = 1, pane = state.paneRight, actions = actions, modifier = Modifier.weight(1f))
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SegmentChip("Panel Kiri", activePane == 0) { activePane = 0 }
                SegmentChip("Panel Kanan", activePane == 1) { activePane = 1 }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (activePane == 0) {
                PaneCard(paneIdx = 0, pane = state.paneLeft, actions = actions, modifier = Modifier.weight(1f))
            } else {
                PaneCard(paneIdx = 1, pane = state.paneRight, actions = actions, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PaneCard(
    paneIdx: Int,
    pane: PaneState,
    actions: AirFtpActions,
    modifier: Modifier = Modifier
) {
    val colors = AirFtpTheme.colors
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconChipButton(
                icon = AppIcons.ArrowUp,
                contentDescription = "Naik",
                onClick = { actions.dispatch("FP|$paneIdx|UP") }
            )
            IconChipButton(
                icon = AppIcons.FolderPlus,
                contentDescription = "Folder baru",
                onClick = { actions.dispatch("FP_MKDIR|$paneIdx") }
            )
            IconChipButton(
                icon = AppIcons.Refresh,
                contentDescription = "Muat ulang",
                onClick = { actions.dispatch("FP|$paneIdx|REF") }
            )
            PressableCardButton(
                onClick = { actions.dispatch("FP|$paneIdx|REMOTE|${if (pane.remote) 0 else 1}") },
                containerColor = if (pane.remote) colors.primarySoft else colors.surfaceSubtle,
                contentColor = if (pane.remote) colors.primary else colors.textPrimary,
                borderColor = colors.border,
                radius = MotionTokens.CompactRadius
            ) {
                Text(if (pane.remote) "Remote" else "Lokal", style = MaterialTheme.typography.labelMedium)
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        BreadcrumbBar(
            path = pane.path,
            onNavigate = { target -> actions.dispatch("FP|$paneIdx|GO|$target") }
        )
        if (pane.error.isNotEmpty()) {
            Text(
                text = pane.error,
                style = MaterialTheme.typography.bodySmall,
                color = colors.danger,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(
                items = pane.entries,
                key = { "p${paneIdx}_${it.isDir}_${it.name}_${it.index}" }
            ) { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .clip(RoundedCornerShape(MotionTokens.CompactRadius))
                        .background(colors.surface)
                        .border(MotionTokens.BorderWidth, colors.border, RoundedCornerShape(MotionTokens.CompactRadius))
                        .clickable {
                            if (item.isDir) actions.dispatch("FP|$paneIdx|OPEN|${item.index}")
                            else actions.dispatch("FP_XFER|$paneIdx|0|${item.index}")
                        }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FileTypeBadge(name = item.name, isDir = item.isDir)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!item.isDir) {
                            Text(
                                text = FormatUtils.bytes(item.size),
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = colors.textSecondary
                            )
                        }
                    }
                    if (!item.isDir) {
                        Icon(
                            imageVector = AppIcons.TransferQueue,
                            contentDescription = "Salin ke panel lain",
                            tint = colors.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
