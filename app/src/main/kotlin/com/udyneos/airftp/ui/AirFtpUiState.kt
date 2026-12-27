package com.udyneos.airftp.ui

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable

@Immutable
data class FileItem(
    val index: Int,
    val name: String,
    val size: Long,
    val isDir: Boolean,
    val mtime: Long = 0L
)

@Immutable
data class AppItem(
    val index: Int,
    val name: String,
    val subtitle: String,
    val size: Long
)

@Immutable
data class TargetItem(
    val index: Int,
    val name: String,
    val state: Int, // 0 idle, 1 sending, 2 done, 3 failed
    val selected: Boolean,
    val isActive: Boolean
)

@Immutable
data class SendFileItem(
    val index: Int,
    val name: String,
    val size: Long
)

@Immutable
data class PaneState(
    val path: String = "/sdcard",
    val remote: Boolean = false,
    val error: String = "",
    val entries: List<FileItem> = emptyList()
)

@Immutable
data class TransferProgress(
    val label: String = "",
    val busy: Boolean = false,
    val done: Long = 0L,
    val total: Long = 0L,
    val speedBps: Double = 0.0,
    val currentFile: String = ""
) {
    val fraction: Float
        get() = if (total > 0L) (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
}

@Immutable
data class BrowserState(
    val open: Boolean = false,
    val purpose: Int = 0, // 2=recvDir, 5=xapkDir, 1/3/4=sendFiles
    val path: String = "/sdcard",
    val entries: List<FileItem> = emptyList()
)

@Immutable
data class PreviewState(
    val open: Boolean = false,
    val bitmap: Bitmap? = null,
    val name: String = "",
    val index: Int = 0,
    val count: Int = 0,
    val message: String = ""
)

@Immutable
data class TextPromptState(
    val title: String,
    val hint: String,
    val numeric: Boolean,
    val initial: String,
    val onConfirm: (String) -> Unit
)

@Immutable
data class ConfirmPromptState(
    val title: String,
    val message: String,
    val positiveLabel: String,
    val isDanger: Boolean = false,
    val onConfirm: () -> Unit
)

@Immutable
data class AirFtpUiState(
    val selectedTab: Int = 0,
    val shizukuOk: Boolean = false,
    val shizukuFailed: Boolean = false,
    val shizukuMsg: String = "Menunggu Shizuku...",
    val updateMsg: String = "",

    // Settings
    val dark: Boolean = false,
    val blurEnabled: Boolean = true,
    val themeStyle: String = "modern",
    val compactLayout: Boolean = false,
    val showHidden: Boolean = false,
    val useTrash: Boolean = true,
    val instShizuku: Boolean = false,
    val autoUpdate: Boolean = true,
    val lang: String = "auto",
    val sysLang: String = "id",
    val xapkDir: String = "/sdcard/AirFTP/XAPK",
    val devName: String = "Android",
    val allowBrowse: Boolean = false,

    // Wi-Fi P2P / Home
    val netPermOk: Boolean = false,
    val netPermMsg: String = "Memeriksa...",
    val listenAddr: String = "",
    val listenPin: String = "",
    val recvDir: String = "/sdcard/AirFTP/Terima",
    val listening: Boolean = false,
    val pairedName: String = "",
    val peers: List<String> = emptyList(),
    val targets: List<TargetItem> = emptyList(),
    val sendList: List<SendFileItem> = emptyList(),

    // File Manager & Dual-Pane
    val fmPath: String = "/sdcard",
    val fmError: String = "",
    val fmFilter: String = "",
    val fmSort: Int = 0,
    val fmAsc: Boolean = true,
    val fmEntries: List<FileItem> = emptyList(),
    val clipCount: Int = 0,
    val clipCut: Boolean = false,
    val paneLeft: PaneState = PaneState("/sdcard"),
    val paneRight: PaneState = PaneState("/sdcard/Download"),
    val bookmarks: List<String> = emptyList(),

    // APK / XAPK
    val apkFilter: String = "",
    val apkSystem: Boolean = false,
    val apps: List<AppItem> = emptyList(),

    // Active Transfers
    val fmProgress: TransferProgress = TransferProgress("File Manager"),
    val apkProgress: TransferProgress = TransferProgress("Backup APK"),
    val netProgress: TransferProgress = TransferProgress("Wi-Fi P2P"),
    val ftpProgress: TransferProgress = TransferProgress("Transfer Dual-Pane"),

    // Overlays
    val browser: BrowserState = BrowserState(),
    val preview: PreviewState = PreviewState(),
    val textPrompt: TextPromptState? = null,
    val confirmPrompt: ConfirmPromptState? = null,
    val latestLog: String = "",
    val logTick: Int = 0
) {
    val activeTransfers: List<TransferProgress>
        get() = listOf(netProgress, fmProgress, apkProgress, ftpProgress).filter { it.busy }

    val primarySpeedBps: Double
        get() = activeTransfers.maxOfOrNull { it.speedBps } ?: 0.0
}

class AirFtpActions(
    val dispatch: (String) -> Unit,
    val selectTab: (Int) -> Unit,
    val dismissTextPrompt: () -> Unit,
    val dismissConfirmPrompt: () -> Unit,
    val onCopyText: (String, String) -> Unit,
    val onToggleApkSystem: (Boolean) -> Unit,
    val onSetFmFilter: (String) -> Unit,
    val onSetApkFilter: (String) -> Unit
)
