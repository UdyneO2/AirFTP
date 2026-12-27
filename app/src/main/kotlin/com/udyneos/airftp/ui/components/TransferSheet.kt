package com.udyneos.airftp.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.udyneos.airftp.ui.AirFtpActions
import com.udyneos.airftp.ui.AirFtpUiState
import com.udyneos.airftp.ui.TransferProgress
import com.udyneos.airftp.ui.icons.AppIcons
import com.udyneos.airftp.ui.theme.AirFtpTheme
import com.udyneos.airftp.ui.theme.MotionTokens
import com.udyneos.airftp.ui.theme.tabular

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferSheet(
    state: AirFtpUiState,
    actions: AirFtpActions,
    onDismiss: () -> Unit
) {
    val colors = AirFtpTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val active = state.activeTransfers
    val hasFailedTargets = state.targets.any { it.state == 3 }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.TransferQueue,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Aktivitas Transfer",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary
                    )
                }
                if (active.isNotEmpty()) {
                    StatusPill(
                        label = "${active.size} berjalan",
                        active = true,
                        accentColor = colors.warning,
                        softBackground = colors.warningSoft
                    )
                }
            }

            if (active.isEmpty()) {
                EmptyStateView(
                    icon = AppIcons.TransferQueue,
                    title = "Tidak ada transfer aktif",
                    subtitle = "Proses kirim, terima, salin, atau backup akan muncul di sini."
                )
            } else {
                active.forEach { item ->
                    TransferProgressCard(
                        progress = item,
                        onCancel = { actions.dispatch("CANCEL") }
                    )
                }
            }

            if (hasFailedTargets) {
                PressableCardButton(
                    onClick = { actions.dispatch("NET_RETRY") },
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = colors.primarySoft,
                    contentColor = colors.primary,
                    borderColor = colors.primary.copy(alpha = 0.3f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(AppIcons.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Ulangi Target Gagal", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun TransferProgressCard(
    progress: TransferProgress,
    onCancel: () -> Unit
) {
    val colors = AirFtpTheme.colors
    val animatedFraction by animateFloatAsState(
        targetValue = progress.fraction,
        animationSpec = MotionTokens.floatSpring(),
        label = "transferFraction"
    )
    val percent = (animatedFraction * 100f).toInt().coerceIn(0, 100)

    AirCard(
        radius = MotionTokens.InnerRadius,
        backgroundColor = colors.surfaceSubtle,
        elevation = 0.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = progress.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = progress.currentFile.ifEmpty { "Memproses..." },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.titleMedium.tabular(),
                color = colors.primary,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        LinearProgressIndicator(
            progress = { animatedFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = colors.primary,
            trackColor = colors.border
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${FormatUtils.speed(progress.speedBps)} · Sisa ${FormatUtils.eta(progress.done, progress.total, progress.speedBps)}",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = colors.textSecondary
            )
            Text(
                text = "${FormatUtils.bytes(progress.done)} / ${FormatUtils.bytes(progress.total)}",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = colors.textTertiary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        PressableCardButton(
            onClick = onCancel,
            modifier = Modifier.fillMaxWidth(),
            containerColor = colors.dangerSoft,
            contentColor = colors.danger,
            borderColor = colors.danger.copy(alpha = 0.25f),
            radius = MotionTokens.CompactRadius
        ) {
            Text("Hentikan Transfer", style = MaterialTheme.typography.labelLarge)
        }
    }
}
