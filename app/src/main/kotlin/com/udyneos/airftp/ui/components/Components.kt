package com.udyneos.airftp.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.udyneos.airftp.ui.icons.AppIcons
import com.udyneos.airftp.ui.theme.AirFtpTheme
import com.udyneos.airftp.ui.theme.MotionTokens
import com.udyneos.airftp.ui.theme.pressScale
import com.udyneos.airftp.ui.theme.tabular
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

@Composable
fun AirCard(
    modifier: Modifier = Modifier,
    radius: Dp = Dp.Unspecified,
    backgroundColor: Color = AirFtpTheme.colors.surface,
    borderColor: Color = AirFtpTheme.colors.border,
    elevation: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val layout = AirFtpTheme.layout
    val actualRadius = if (radius == Dp.Unspecified) layout.outerRadius else radius
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(actualRadius),
        color = backgroundColor,
        border = BorderStroke(layout.borderWidth, borderColor),
        shadowElevation = elevation
    ) {
        Column(
            modifier = Modifier.padding(layout.cardPadding),
            content = content
        )
    }
}

@Composable
fun PressableCardButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = AirFtpTheme.colors.primary,
    contentColor: Color = AirFtpTheme.colors.onPrimary,
    borderColor: Color? = null,
    radius: Dp = Dp.Unspecified,
    content: @Composable () -> Unit
) {
    val layout = AirFtpTheme.layout
    val actualRadius = if (radius == Dp.Unspecified) layout.buttonRadius else radius
    val interaction = remember { MutableInteractionSource() }
    Surface(
        modifier = modifier
            .pressScale(interaction)
            .clip(RoundedCornerShape(actualRadius))
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        shape = RoundedCornerShape(actualRadius),
        color = if (enabled) containerColor else AirFtpTheme.colors.surfaceSubtle,
        contentColor = if (enabled) contentColor else AirFtpTheme.colors.textTertiary,
        border = borderColor?.let { BorderStroke(layout.borderWidth, it) }
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
fun IconChipButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = AirFtpTheme.colors.textPrimary,
    containerColor: Color = AirFtpTheme.colors.surfaceSubtle,
    borderColor: Color = AirFtpTheme.colors.border
) {
    val layout = AirFtpTheme.layout
    val chipShape = when (layout.themeStyle) {
        "xiaomi", "oneui" -> CircleShape
        else -> RoundedCornerShape(layout.compactRadius)
    }
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(40.dp)
            .pressScale(interaction, 0.92f)
            .clip(chipShape)
            .background(containerColor)
            .border(layout.borderWidth, borderColor, chipShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
fun ThemedIconBadge(
    icon: ImageVector,
    contentDescription: String?,
    accentColor: Color,
    modifier: Modifier = Modifier,
    softBackground: Color? = null
) {
    val layout = AirFtpTheme.layout
    when (layout.iconBadgeStyle) {
        "ios_solid" -> {
            Box(
                modifier = modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(layout.iconBadgeRadius))
                    .background(accentColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = Color.White,
                    modifier = Modifier.size(layout.iconSize)
                )
            }
        }
        "circle_tint" -> {
            Box(
                modifier = modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(softBackground ?: accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = accentColor,
                    modifier = Modifier.size(layout.iconSize)
                )
            }
        }
        "soft_squircle" -> {
            Box(
                modifier = modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(layout.iconBadgeRadius))
                    .background(softBackground ?: accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = accentColor,
                    modifier = Modifier.size(layout.iconSize)
                )
            }
        }
        else -> {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = accentColor,
                modifier = modifier.size(layout.iconSize)
            )
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    active: Boolean,
    accentColor: Color,
    softBackground: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(softBackground)
            .border(MotionTokens.BorderWidth, accentColor.copy(alpha = 0.25f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PulsingDot(active = active, color = accentColor)
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = accentColor,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun PulsingDot(
    active: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(12.dp),
        contentAlignment = Alignment.Center
    ) {
        if (active) {
            val transition = rememberInfiniteTransition(label = "pulse")
            val scale by transition.animateFloat(
                initialValue = 0.7f,
                targetValue = 1.6f,
                animationSpec = infiniteRepeatable(
                    animation = tween(MotionTokens.PulseDurationMs),
                    repeatMode = RepeatMode.Restart
                ),
                label = "pulseScale"
            )
            val alpha by transition.animateFloat(
                initialValue = 0.55f,
                targetValue = 0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(MotionTokens.PulseDurationMs),
                    repeatMode = RepeatMode.Restart
                ),
                label = "pulseAlpha"
            )
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        this.alpha = alpha
                    }
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
    }
}

@Composable
fun BreadcrumbBar(
    path: String,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AirFtpTheme.colors
    val parts = remember(path) {
        val clean = path.trim('/').split('/').filter { it.isNotEmpty() }
        if (clean.isEmpty()) listOf("/" to "/")
        else {
            buildList {
                var acc = ""
                for (seg in clean) {
                    acc = "$acc/$seg"
                    add(seg to acc)
                }
            }
        }
    }
    val scroll = rememberScrollState()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scroll)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        parts.forEachIndexed { idx, (label, target) ->
            val isLast = idx == parts.lastIndex
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isLast) colors.primarySoft else Color.Transparent)
                    .clickable { onNavigate(target) }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (label == "sdcard" && idx == 0) "Internal" else label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isLast) colors.primary else colors.textSecondary,
                    fontWeight = if (isLast) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1
                )
            }
            if (!isLast) {
                Icon(
                    imageVector = AppIcons.ChevronRight,
                    contentDescription = null,
                    tint = colors.textTertiary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val colors = AirFtpTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surfaceSubtle)
                .border(MotionTokens.BorderWidth, colors.border, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary
        )
    }
}

@Composable
fun QrCodeImage(
    payload: String,
    size: Dp = 200.dp,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(payload) {
        try {
            val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, 512, 512)
            val w = matrix.width
            val h = matrix.height
            val pixels = IntArray(w * h)
            for (y in 0 until h) {
                val offset = y * w
                for (x in 0 until w) {
                    pixels[offset + x] = if (matrix.get(x, y)) AndroidColor.BLACK else AndroidColor.WHITE
                }
            }
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, w, 0, 0, w, h)
            }
        } catch (_: Throwable) {
            null
        }
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(MotionTokens.InnerRadius))
            .background(Color.White)
            .border(MotionTokens.BorderWidth, AirFtpTheme.colors.border, RoundedCornerShape(MotionTokens.InnerRadius))
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Kode QR",
                modifier = Modifier.size(size - 24.dp)
            )
        } else {
            Text(
                text = "QR gagal",
                style = MaterialTheme.typography.bodySmall,
                color = AirFtpTheme.colors.textSecondary
            )
        }
    }
}

@Composable
fun FileTypeBadge(
    name: String,
    isDir: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = AirFtpTheme.colors
    val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
    val (icon, tint, bg) = when {
        isDir -> Triple(AppIcons.Folder, colors.primary, colors.primarySoft)
        ext in setOf("apk", "xapk", "apks", "apkm") -> Triple(AppIcons.FileApk, colors.success, colors.successSoft)
        ext in setOf("zip", "rar", "7z", "tar", "gz", "xz") -> Triple(AppIcons.FileZip, colors.warning, colors.warningSoft)
        ext in setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "bmp", "mp4", "mkv", "mov", "avi", "mp3", "flac", "wav", "ogg") ->
            Triple(AppIcons.FileMedia, colors.primary, colors.primarySoft)
        ext in setOf("kt", "java", "cpp", "c", "h", "py", "js", "ts", "json", "xml", "yaml", "yml", "sh", "html", "css", "md") ->
            Triple(AppIcons.FileCode, colors.textPrimary, colors.surfaceSubtle)
        ext in setOf("pdf", "doc", "docx", "txt", "csv", "xls", "xlsx", "ppt", "pptx") ->
            Triple(AppIcons.FileDoc, colors.textSecondary, colors.surfaceSubtle)
        else -> Triple(AppIcons.FileGeneric, colors.textSecondary, colors.surfaceSubtle)
    }

    Box(
        modifier = modifier
            .size(40.dp)
            .clip(RoundedCornerShape(MotionTokens.CompactRadius))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = AirFtpTheme.colors.textSecondary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        trailing?.invoke()
    }
}

object FormatUtils {
    fun bytes(b: Long): String {
        val v = max(0L, b).toDouble()
        return when {
            v >= 1_073_741_824.0 -> String.format(Locale.US, "%.2f GB", v / 1_073_741_824.0)
            v >= 1_048_576.0 -> String.format(Locale.US, "%.1f MB", v / 1_048_576.0)
            v >= 1024.0 -> String.format(Locale.US, "%.0f KB", v / 1024.0)
            else -> "${max(0L, b)} B"
        }
    }

    fun speed(bps: Double): String {
        if (bps <= 0.0) return "0 KB/s"
        return when {
            bps >= 1_048_576.0 -> String.format(Locale.US, "%.1f MB/s", bps / 1_048_576.0)
            else -> String.format(Locale.US, "%.0f KB/s", bps / 1024.0)
        }
    }

    fun eta(done: Long, total: Long, bps: Double): String {
        if (total <= done || bps <= 1.0) return "--"
        val sec = ((total - done) / bps).toLong().coerceAtLeast(0L)
        return when {
            sec >= 3600 -> "${sec / 3600}j ${(sec % 3600) / 60}m"
            sec >= 60 -> "${sec / 60}m ${sec % 60}d"
            else -> "${sec}d"
        }
    }

    fun date(mtimeSec: Long): String {
        if (mtimeSec <= 0L) return ""
        return try {
            val ms = if (mtimeSec < 10_000_000_000L) mtimeSec * 1000L else mtimeSec
            SimpleDateFormat("d MMM yyyy", Locale("id", "ID")).format(Date(ms))
        } catch (_: Throwable) {
            ""
        }
    }
}

@Composable
fun MetricText(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    valueColor: Color = AirFtpTheme.colors.textPrimary
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.tabular(),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = AirFtpTheme.colors.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
