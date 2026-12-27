package com.udyneos.airftp.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import java.util.Locale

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

        AnimatedVisibility(visible = !state.shizukuOk) {
            Column {
                Spacer(modifier = Modifier.height(8.dp))
                AirCard(
                    backgroundColor = if (state.shizukuFailed) colors.dangerSoft else colors.warningSoft,
                    borderColor = (if (state.shizukuFailed) colors.danger else colors.warning).copy(alpha = 0.35f),
                    radius = MotionTokens.InnerRadius,
                    elevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Warning,
                            contentDescription = null,
                            tint = if (state.shizukuFailed) colors.danger else colors.warning,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = state.shizukuMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        PressableCardButton(
                            onClick = { actions.dispatch("CONNECT") },
                            containerColor = colors.surface,
                            contentColor = colors.textPrimary,
                            borderColor = colors.border,
                            radius = MotionTokens.CompactRadius
                        ) {
                            Text("Sambung", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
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
    var selectMode by remember { mutableStateOf(false) }
    val selected = remember(state.fmPath, state.fmFilter, state.fmEntries.size) { mutableStateListOf<Int>() }
    var searchOpen by remember { mutableStateOf(false) }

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
                onClick = { searchOpen = !searchOpen; if (!searchOpen && state.fmFilter.isNotEmpty()) actions.onSetFmFilter("") },
                tint = if (searchOpen || state.fmFilter.isNotEmpty()) colors.primary else colors.textPrimary,
                containerColor = if (searchOpen || state.fmFilter.isNotEmpty()) colors.primarySoft else colors.surfaceSubtle
            )
            IconChipButton(
                icon = AppIcons.Sort,
                contentDescription = "Urutkan",
                onClick = { actions.dispatch("FM|SORT|${(state.fmSort + 1) % 3}") }
            )
            IconChipButton(
                icon = AppIcons.Check,
                contentDescription = "Pilih banyak",
                onClick = {
                    selectMode = !selectMode
                    if (!selectMode) selected.clear()
                },
                tint = if (selectMode) colors.primary else colors.textPrimary,
                containerColor = if (selectMode) colors.primarySoft else colors.surfaceSubtle,
                borderColor = if (selectMode) colors.primary.copy(alpha = 0.35f) else colors.border
            )
            IconChipButton(
                icon = AppIcons.Refresh,
                contentDescription = "Muat ulang",
                onClick = { actions.dispatch("FM|REF") }
            )
        }

        // Batch action bar when multi-select active
        AnimatedVisibility(visible = selectMode || selected.isNotEmpty()) {
            Column {
                Spacer(modifier = Modifier.height(8.dp))
                AirCard(
                    radius = MotionTokens.InnerRadius,
                    backgroundColor = colors.primarySoft,
                    borderColor = colors.primary.copy(alpha = 0.3f),
                    elevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${selected.size} dipilih",
                            style = MaterialTheme.typography.labelLarge.tabular(),
                            color = colors.primary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Pilih semua",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        selected.clear()
                                        selected.addAll(state.fmEntries.map { it.index })
                                    }
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                            Text(
                                text = "Selesai",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        selected.clear()
                                        selectMode = false
                                    }
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (selected.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        val csv = selected.joinToString(",")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BatchActionChip("Kirim Wi-Fi", AppIcons.WifiAir, colors.primary, colors.surface) {
                                actions.dispatch("FM|SEND|$csv")
                                selected.clear(); selectMode = false
                            }
                            BatchActionChip("Salin", AppIcons.Copy, colors.textPrimary, colors.surface) {
                                actions.dispatch("FM|COPY|$csv")
                                selected.clear(); selectMode = false
                            }
                            BatchActionChip("Potong", AppIcons.Paste, colors.textPrimary, colors.surface) {
                                actions.dispatch("FM|CUT|$csv")
                                selected.clear(); selectMode = false
                            }
                            BatchActionChip("ZIP", AppIcons.FileZip, colors.warning, colors.surface) {
                                actions.dispatch("FM|ZIP|$csv")
                                selected.clear(); selectMode = false
                            }
                            BatchActionChip("Hapus", AppIcons.Trash, colors.danger, colors.dangerSoft) {
                                actions.dispatch("FM|DEL|$csv")
                                selected.clear(); selectMode = false
                            }
                        }
                    }
                }
            }
        }

        if (state.clipCount > 0 && !selectMode) {
            Spacer(modifier = Modifier.height(8.dp))
            PressableCardButton(
                onClick = { actions.dispatch("FM|PASTE") },
                containerColor = colors.primarySoft,
                contentColor = colors.primary,
                borderColor = colors.primary.copy(alpha = 0.25f),
                radius = MotionTokens.CompactRadius,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(AppIcons.Paste, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Tempel ${state.clipCount} item (${if (state.clipCut) "potong" else "salin"}) di sini",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        AnimatedVisibility(visible = searchOpen || state.fmFilter.isNotEmpty()) {
            Column {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.fmFilter,
                    onValueChange = { actions.onSetFmFilter(it) },
                    placeholder = { Text("Cari file atau folder...") },
                    singleLine = true,
                    leadingIcon = {
                        Icon(AppIcons.Search, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        if (state.fmFilter.isNotEmpty()) {
                            Icon(
                                AppIcons.Close,
                                contentDescription = "Hapus pencarian",
                                tint = colors.textSecondary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { actions.onSetFmFilter("") }
                            )
                        }
                    },
                    shape = RoundedCornerShape(MotionTokens.CompactRadius),
                    modifier = Modifier.fillMaxWidth()
                )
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
                    val isChecked = selected.contains(item.index)
                    FileRowItem(
                        item = item,
                        selectMode = selectMode,
                        checked = isChecked,
                        onToggleCheck = {
                            if (isChecked) selected.remove(item.index) else selected.add(item.index)
                        },
                        onOpen = {
                            if (selectMode) {
                                if (isChecked) selected.remove(item.index) else selected.add(item.index)
                            } else {
                                if (item.isDir) actions.dispatch("FM|OPEN|${item.index}")
                                else actions.dispatch("FM|VIEW|${item.index}")
                            }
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
private fun BatchActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    bg: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(MotionTokens.BorderWidth, tint.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = tint, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun FileRowItem(
    item: FileItem,
    selectMode: Boolean,
    checked: Boolean,
    onToggleCheck: () -> Unit,
    onOpen: () -> Unit,
    onAction: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AirFtpTheme.colors
    var menuOpen by remember { mutableStateOf(false) }
    val ext = item.name.substringAfterLast('.', "").lowercase(Locale.ROOT)
    val isApk = !item.isDir && ext in setOf("apk", "xapk", "apks", "apkm")
    val isZip = !item.isDir && ext == "zip"
    val isImage = !item.isDir && ext in setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "bmp")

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
            .background(if (checked) colors.primarySoft else colors.surface)
            .border(
                MotionTokens.BorderWidth,
                if (checked) colors.primary.copy(alpha = 0.4f) else colors.border,
                RoundedCornerShape(MotionTokens.InnerRadius)
            )
            .clickable(onClick = onOpen)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (selectMode) {
            Checkbox(
                checked = checked,
                onCheckedChange = { onToggleCheck() }
            )
        }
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
        if (!selectMode) {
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
                    if (isApk) {
                        DropdownMenuItem(text = { Text("Pasang") }, onClick = { menuOpen = false; onAction("INSTALL") })
                    }
                    if (isZip) {
                        DropdownMenuItem(text = { Text("Ekstrak") }, onClick = { menuOpen = false; onAction("UNZIP") })
                    }
                    if (isImage) {
                        DropdownMenuItem(text = { Text("Pratinjau") }, onClick = { menuOpen = false; onAction("PREVIEW") })
                    }
                    DropdownMenuItem(text = { Text("Salin") }, onClick = { menuOpen = false; onAction("COPY") })
                    DropdownMenuItem(text = { Text("Potong") }, onClick = { menuOpen = false; onAction("CUT") })
                    DropdownMenuItem(text = { Text("Ganti Nama") }, onClick = { menuOpen = false; onAction("REN") })
                    DropdownMenuItem(text = { Text("Kompres ZIP") }, onClick = { menuOpen = false; onAction("ZIP") })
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
            PaneCard(paneIdx = 0, pane = state.paneLeft, bookmarks = state.bookmarks, actions = actions, modifier = Modifier.weight(1f))
            PaneCard(paneIdx = 1, pane = state.paneRight, bookmarks = state.bookmarks, actions = actions, modifier = Modifier.weight(1f))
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
                PaneCard(paneIdx = 0, pane = state.paneLeft, bookmarks = state.bookmarks, actions = actions, modifier = Modifier.weight(1f))
            } else {
                PaneCard(paneIdx = 1, pane = state.paneRight, bookmarks = state.bookmarks, actions = actions, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PaneCard(
    paneIdx: Int,
    pane: PaneState,
    bookmarks: List<String>,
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
                icon = AppIcons.Bookmark,
                contentDescription = "Simpan bookmark",
                onClick = { actions.dispatch("BM|${pane.path}") },
                tint = if (pane.path in bookmarks) colors.primary else colors.textPrimary,
                containerColor = if (pane.path in bookmarks) colors.primarySoft else colors.surfaceSubtle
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
        if (bookmarks.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                bookmarks.forEach { bm ->
                    val label = bm.trimEnd('/').substringAfterLast('/').ifEmpty { bm }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surfaceSubtle)
                            .border(MotionTokens.BorderWidth, colors.border, RoundedCornerShape(8.dp))
                            .clickable { actions.dispatch("FP|$paneIdx|GO|$bm") }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, maxLines = 1)
                    }
                }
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
