package com.udyneos.airftp.ui

data class FmEntry(
    val name: String,
    val size: Long,
    val isDir: Boolean,
    val mtime: Long = 0L,
    val selected: Boolean = false,
)

data class TargetState(
    val name: String,
    val state: Int = 0,
    val on: Boolean = true,
    val active: Boolean = false,
)

data class PaneState(
    val path: String = "/sdcard",
    val remote: Boolean = false,
    val error: String = "",
    val entries: List<FmEntry> = emptyList(),
    val selection: Set<Int> = emptySet(),
)

data class ApkEntryUi(
    val label: String,
    val pkg: String,
    val version: String,
    val size: Long,
    val system: Boolean,
)

data class TransferProgress(
    val busy: Boolean = false,
    val done: Long = 0L,
    val total: Long = 0L,
    val speed: Double = 0.0,
    val current: String = "",
)

data class UiState(
    val selectedTab: Int = 0,
    val dark: Boolean = false,
    val showHidden: Boolean = false,
    val trashEnabled: Boolean = true,
    val shizukuOk: Boolean = false,
    val shizukuFailed: Boolean = false,
    val netPermOk: Boolean = false,
    val netPermMsg: String = "",
    val peers: List<String> = emptyList(),
    val targets: List<TargetState> = emptyList(),
    val sendList: List<String> = emptyList(),
    val listening: Boolean = false,
    val netAddr: String = "",
    val netPin: String = "",
    val recvDir: String = "",
    val allowBrowse: Boolean = false,
    val pairedName: String = "",
    val fmPath: String = "/sdcard",
    val fmFilter: String = "",
    val fmError: String = "",
    val fmEntries: List<FmEntry> = emptyList(),
    val fmSelection: Set<Int> = emptySet(),
    val fmGrid: Boolean = false,
    val fmProgress: TransferProgress = TransferProgress(),
    val netProgress: TransferProgress = TransferProgress(),
    val recvProgress: TransferProgress = TransferProgress(),
    val ftpProgress: TransferProgress = TransferProgress(),
    val apkProgress: TransferProgress = TransferProgress(),
    val leftPane: PaneState = PaneState(),
    val rightPane: PaneState = PaneState(),
    val pendingDialog: String? = null,
    val previewOpen: Boolean = false,
    val previewPaths: List<String> = emptyList(),
    val previewIndex: Int = 0,
    val apkOpen: Boolean = false,
    val apkFilter: String = "",
    val apkSystem: Boolean = false,
    val apkEntries: List<ApkEntryUi> = emptyList(),
    val apkSelection: Set<Int> = emptySet(),
    val browserOpen: Boolean = false,
    val browserPurpose: Int = 0,
    val browserPath: String = "/sdcard",
    val browserEntries: List<FmEntry> = emptyList(),
    val xapkDir: String = "/sdcard/AirFTP/XAPK",
)