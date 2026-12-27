package com.udyneos.airftp.ui

import android.graphics.Bitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.nio.ByteBuffer

/**
 * Thread-safe state bridge between MainActivity's existing Shizuku/FTP/NSD
 * business logic and the Jetpack Compose UI layer.
 */
class ComposeUiBridge {
    private val _state = MutableStateFlow(AirFtpUiState())
    val state: StateFlow<AirFtpUiState> = _state.asStateFlow()

    fun selectTab(idx: Int) {
        _state.update { it.copy(selectedTab = idx.coerceIn(0, 3)) }
    }

    fun log(msg: String) {
        _state.update { it.copy(latestLog = msg, logTick = it.logTick + 1) }
    }

    fun setShizuku(ok: Boolean, msg: String) {
        _state.update { it.copy(shizukuOk = ok, shizukuMsg = msg) }
    }

    fun setShizukuFailed(failed: Boolean) {
        _state.update { it.copy(shizukuFailed = failed) }
    }

    fun setUpdateMsg(msg: String) {
        _state.update { it.copy(updateMsg = msg) }
    }

    fun setSettings(
        dark: Boolean,
        hidden: Boolean,
        trash: Boolean,
        xapkDir: String,
        devName: String,
        instShizuku: Boolean,
        autoUpdate: Boolean,
        lang: String,
        sysLang: String
    ) {
        _state.update {
            it.copy(
                dark = dark,
                showHidden = hidden,
                useTrash = trash,
                xapkDir = xapkDir,
                devName = devName,
                instShizuku = instShizuku,
                autoUpdate = autoUpdate,
                lang = lang,
                sysLang = sysLang
            )
        }
    }


    fun setAppearance(blurEnabled: Boolean, themeStyle: String, compactLayout: Boolean) {
        _state.update {
            it.copy(
                blurEnabled = blurEnabled,
                themeStyle = themeStyle,
                compactLayout = compactLayout
            )
        }
    }

    fun setAllowBrowse(allow: Boolean) {
        _state.update { it.copy(allowBrowse = allow) }
    }

    fun setFm(
        path: String,
        err: String,
        filter: String,
        sort: Int,
        asc: Boolean,
        names: Array<String>,
        sizes: LongArray,
        dirs: BooleanArray,
        mtimes: LongArray
    ) {
        val entries = List(names.size) { i ->
            FileItem(
                index = i,
                name = names[i],
                size = sizes.getOrElse(i) { 0L },
                isDir = dirs.getOrElse(i) { false },
                mtime = mtimes.getOrElse(i) { 0L }
            )
        }
        _state.update {
            it.copy(
                fmPath = path,
                fmError = err,
                fmFilter = filter,
                fmSort = sort,
                fmAsc = asc,
                fmEntries = entries
            )
        }
    }

    fun setClip(count: Int, cut: Boolean) {
        _state.update { it.copy(clipCount = count, clipCut = cut) }
    }

    fun setFmProgress(busy: Boolean, done: Long, total: Long, speed: Double, cur: String) {
        _state.update {
            it.copy(
                fmProgress = TransferProgress("File Manager", busy, done, total, speed, cur)
            )
        }
    }

    fun setApps(filter: String, names: Array<String>, subs: Array<String>, sizes: LongArray) {
        val list = List(names.size) { i ->
            AppItem(
                index = i,
                name = names[i],
                subtitle = subs.getOrElse(i) { "" },
                size = sizes.getOrElse(i) { 0L }
            )
        }
        _state.update { it.copy(apkFilter = filter, apps = list) }
    }

    fun setApkSystem(sys: Boolean) {
        _state.update { it.copy(apkSystem = sys) }
    }

    fun setApkProgress(busy: Boolean, done: Long, total: Long, speed: Double, cur: String) {
        _state.update {
            it.copy(
                apkProgress = TransferProgress("Backup APK", busy, done, total, speed, cur)
            )
        }
    }

    fun setNetPerm(ok: Boolean, msg: String) {
        _state.update { it.copy(netPermOk = ok, netPermMsg = msg) }
    }

    fun setPeers(names: Array<String>) {
        _state.update { it.copy(peers = names.toList()) }
    }

    fun setTargets(names: Array<String>, states: IntArray, on: BooleanArray, active: Int) {
        val list = List(names.size) { i ->
            TargetItem(
                index = i,
                name = names[i],
                state = states.getOrElse(i) { 0 },
                selected = on.getOrElse(i) { true },
                isActive = i == active
            )
        }
        _state.update { it.copy(targets = list) }
    }

    fun setNetInfo(addr: String, pin: String, recvDir: String, listening: Boolean, paired: String) {
        _state.update {
            it.copy(
                listenAddr = addr,
                listenPin = pin,
                recvDir = recvDir,
                listening = listening,
                pairedName = paired
            )
        }
    }

    fun setSendList(names: Array<String>, sizes: LongArray) {
        val list = List(names.size) { i ->
            SendFileItem(i, names[i], sizes.getOrElse(i) { 0L })
        }
        _state.update { it.copy(sendList = list) }
    }

    fun setNetProgress(busy: Boolean, done: Long, total: Long, speed: Double, cur: String) {
        _state.update {
            it.copy(
                netProgress = TransferProgress("Wi-Fi P2P", busy, done, total, speed, cur)
            )
        }
    }

    fun setPane(
        idx: Int,
        path: String,
        remote: Boolean,
        err: String,
        names: Array<String>,
        sizes: LongArray,
        dirs: BooleanArray
    ) {
        val entries = List(names.size) { i ->
            FileItem(
                index = i,
                name = names[i],
                size = sizes.getOrElse(i) { 0L },
                isDir = dirs.getOrElse(i) { false }
            )
        }
        val pane = PaneState(path, remote, err, entries)
        _state.update {
            if (idx == 0) it.copy(paneLeft = pane) else it.copy(paneRight = pane)
        }
    }

    fun setBookmarks(paths: Array<String>) {
        _state.update { it.copy(bookmarks = paths.toList()) }
    }

    fun setFtpProgress(busy: Boolean, done: Long, total: Long, speed: Double, cur: String) {
        _state.update {
            it.copy(
                ftpProgress = TransferProgress("Transfer Dual-Pane", busy, done, total, speed, cur)
            )
        }
    }

    fun setBrowser(
        open: Boolean,
        purpose: Int,
        path: String,
        names: Array<String>,
        sizes: LongArray,
        dirs: BooleanArray
    ) {
        val entries = List(names.size) { i ->
            FileItem(
                index = i,
                name = names[i],
                size = sizes.getOrElse(i) { 0L },
                isDir = dirs.getOrElse(i) { false }
            )
        }
        _state.update {
            it.copy(browser = BrowserState(open, purpose, path, entries))
        }
    }

    fun setPreview(
        w: Int,
        h: Int,
        buf: ByteBuffer?,
        name: String,
        idx: Int,
        cnt: Int,
        msg: String
    ) {
        val bmp = if (w > 0 && h > 0 && buf != null) {
            try {
                buf.rewind()
                Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
                    copyPixelsFromBuffer(buf)
                }
            } catch (_: Throwable) {
                null
            }
        } else null

        _state.update {
            it.copy(preview = PreviewState(true, bmp, name, idx, cnt, msg))
        }
    }

    fun closePreview() {
        _state.update { it.copy(preview = PreviewState(open = false)) }
    }

    fun showTextPrompt(title: String, hint: String, numeric: Boolean, initial: String, onOk: (String) -> Unit) {
        _state.update { it.copy(textPrompt = TextPromptState(title, hint, numeric, initial, onOk)) }
    }

    fun dismissTextPrompt() {
        _state.update { it.copy(textPrompt = null) }
    }

    fun showConfirmPrompt(title: String, message: String, yesLabel: String, isDanger: Boolean, onYes: () -> Unit) {
        _state.update { it.copy(confirmPrompt = ConfirmPromptState(title, message, yesLabel, isDanger, onYes)) }
    }

    fun dismissConfirmPrompt() {
        _state.update { it.copy(confirmPrompt = null) }
    }
}
