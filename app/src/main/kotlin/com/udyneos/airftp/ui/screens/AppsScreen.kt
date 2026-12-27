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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.udyneos.airftp.ui.AirFtpActions
import com.udyneos.airftp.ui.AirFtpUiState
import androidx.compose.animation.AnimatedVisibility
import com.udyneos.airftp.ui.components.AirCard
import com.udyneos.airftp.ui.components.EmptyStateView
import com.udyneos.airftp.ui.components.FormatUtils
import com.udyneos.airftp.ui.components.IconChipButton
import com.udyneos.airftp.ui.components.PressableCardButton
import com.udyneos.airftp.ui.icons.AppIcons
import com.udyneos.airftp.ui.theme.AirFtpTheme
import com.udyneos.airftp.ui.theme.MotionTokens
import com.udyneos.airftp.ui.theme.tabular

@Composable
fun AppsScreen(
    state: AirFtpUiState,
    actions: AirFtpActions,
    modifier: Modifier = Modifier
) {
    val colors = AirFtpTheme.colors
    val selected = remember(state.apps.size, state.apkFilter, state.apkSystem) { mutableStateListOf<Int>() }
    var asXapk by remember { mutableStateOf(false) }
    var withObb by remember { mutableStateOf(false) }
    var withData by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = MotionTokens.ScreenPadding)
            .padding(top = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Backup Aplikasi",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )
                Text(
                    text = "${state.apps.size} aplikasi tersedia",
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = colors.textSecondary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconChipButton(
                    icon = AppIcons.Search,
                    contentDescription = "Cari aplikasi",
                    onClick = { searchOpen = !searchOpen; if (!searchOpen && state.apkFilter.isNotEmpty()) actions.onSetApkFilter("") },
                    tint = if (searchOpen || state.apkFilter.isNotEmpty()) colors.primary else colors.textPrimary,
                    containerColor = if (searchOpen || state.apkFilter.isNotEmpty()) colors.primarySoft else colors.surfaceSubtle
                )
                IconChipButton(
                    icon = AppIcons.Refresh,
                    contentDescription = "Muat ulang",
                    onClick = { actions.dispatch("APK|REF") }
                )
            }
        }

        AnimatedVisibility(visible = searchOpen || state.apkFilter.isNotEmpty()) {
            Column {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.apkFilter,
                    onValueChange = { actions.onSetApkFilter(it) },
                    placeholder = { Text("Cari nama aplikasi atau paket...") },
                    singleLine = true,
                    leadingIcon = {
                        Icon(AppIcons.Search, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        if (state.apkFilter.isNotEmpty()) {
                            Icon(
                                AppIcons.Close,
                                contentDescription = "Hapus pencarian",
                                tint = colors.textSecondary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { actions.onSetApkFilter("") }
                            )
                        }
                    },
                    shape = RoundedCornerShape(MotionTokens.CompactRadius),
                    modifier = Modifier.fillMaxWidth()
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

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = state.apkSystem,
                onClick = { actions.dispatch("APK|SYS|${if (state.apkSystem) 0 else 1}") },
                label = { Text("Sistem") }
            )
            FilterChip(
                selected = asXapk,
                onClick = { asXapk = !asXapk },
                label = { Text("XAPK") }
            )
            if (asXapk) {
                FilterChip(
                    selected = withObb,
                    onClick = { withObb = !withObb },
                    label = { Text("OBB") }
                )
                FilterChip(
                    selected = withData,
                    onClick = { withData = !withData },
                    label = { Text("Data") }
                )
            }
        }

        if (selected.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            val flags = (if (withObb) 1 else 0) or (if (withData) 2 else 0)
            PressableCardButton(
                onClick = {
                    val idxCsv = selected.joinToString(",")
                    actions.dispatch("APK_GO|${if (asXapk) 1 else 0}|$flags|$idxCsv")
                    selected.clear()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(AppIcons.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Backup ${selected.size} ${if (asXapk) "XAPK" else "APK"}",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (state.apps.isEmpty()) {
            EmptyStateView(
                icon = AppIcons.FileApk,
                title = "Belum ada aplikasi dimuat",
                subtitle = "Tekan muat ulang atau ubah filter pencarian."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(
                    items = state.apps,
                    key = { "${it.index}_${it.subtitle}" }
                ) { app ->
                    val isChecked = selected.contains(app.index)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .clip(RoundedCornerShape(MotionTokens.InnerRadius))
                            .background(if (isChecked) colors.primarySoft else colors.surface)
                            .border(
                                MotionTokens.BorderWidth,
                                if (isChecked) colors.primary.copy(alpha = 0.35f) else colors.border,
                                RoundedCornerShape(MotionTokens.InnerRadius)
                            )
                            .clickable {
                                if (isChecked) selected.remove(app.index) else selected.add(app.index)
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { on ->
                                if (on && !isChecked) selected.add(app.index)
                                else if (!on) selected.remove(app.index)
                            }
                        )
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(MotionTokens.CompactRadius))
                                .background(colors.successSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.FileApk,
                                contentDescription = null,
                                tint = colors.success,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = app.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = FormatUtils.bytes(app.size),
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = colors.textSecondary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
