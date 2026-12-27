package com.udyneos.airftp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.udyneos.airftp.ui.AirFtpActions
import com.udyneos.airftp.ui.BrowserState
import com.udyneos.airftp.ui.icons.AppIcons
import com.udyneos.airftp.ui.theme.AirFtpTheme
import com.udyneos.airftp.ui.theme.MotionTokens
import com.udyneos.airftp.ui.theme.tabular

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderBrowserSheet(
    browser: BrowserState,
    actions: AirFtpActions
) {
    if (!browser.open) return
    val colors = AirFtpTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isPickDir = browser.purpose == 2 || browser.purpose == 5
    val selected = remember(browser.path, browser.open) { mutableStateListOf<Int>() }

    ModalBottomSheet(
        onDismissRequest = { actions.dispatch("BCLOSE") },
        sheetState = sheetState,
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (browser.purpose) {
                        2 -> "Pilih Folder Terima"
                        5 -> "Pilih Folder XAPK"
                        else -> "Pilih File untuk Dikirim"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconChipButton(
                        icon = AppIcons.ArrowUp,
                        contentDescription = "Folder induk",
                        onClick = { actions.dispatch("BUP") }
                    )
                    IconChipButton(
                        icon = AppIcons.FolderPlus,
                        contentDescription = "Buat folder",
                        onClick = { actions.dispatch("BNEWDIR") }
                    )
                }
            }

            BreadcrumbBar(
                path = browser.path,
                onNavigate = { target -> actions.dispatch("BGO|$target") }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(
                    items = browser.entries,
                    key = { "${it.isDir}_${it.name}_${it.index}" }
                ) { item ->
                    val checked = selected.contains(item.index)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .clip(RoundedCornerShape(MotionTokens.CompactRadius))
                            .background(if (checked) colors.primarySoft else colors.surfaceSubtle)
                            .border(
                                MotionTokens.BorderWidth,
                                if (checked) colors.primary.copy(alpha = 0.4f) else colors.border,
                                RoundedCornerShape(MotionTokens.CompactRadius)
                            )
                            .clickable {
                                if (item.isDir) {
                                    actions.dispatch("BOPEN|${item.index}")
                                } else if (!isPickDir) {
                                    if (checked) selected.remove(item.index) else selected.add(item.index)
                                }
                            }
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
                            if (!item.isDir) {
                                Text(
                                    text = FormatUtils.bytes(item.size),
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = colors.textSecondary
                                )
                            }
                        }
                        if (item.isDir) {
                            Icon(
                                imageVector = AppIcons.ChevronRight,
                                contentDescription = null,
                                tint = colors.textTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        } else if (!isPickDir) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { on ->
                                    if (on && !checked) selected.add(item.index)
                                    else if (!on) selected.remove(item.index)
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PressableCardButton(
                    onClick = { actions.dispatch("BCLOSE") },
                    modifier = Modifier.weight(1f),
                    containerColor = colors.surfaceSubtle,
                    contentColor = colors.textPrimary,
                    borderColor = colors.border
                ) {
                    Text("Tutup", style = MaterialTheme.typography.labelLarge)
                }
                PressableCardButton(
                    onClick = {
                        if (isPickDir) actions.dispatch("BDIR")
                        else actions.dispatch("BFILES|${selected.joinToString(",")}")
                    },
                    enabled = isPickDir || selected.isNotEmpty(),
                    modifier = Modifier.weight(1.4f)
                ) {
                    Text(
                        text = if (isPickDir) "Pilih Folder Ini" else "Tambah (${selected.size})",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
