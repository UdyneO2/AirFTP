package com.udyneos.airftp

import android.Manifest
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import android.content.ClipboardManager
import com.udyneos.airftp.ui.AirFtpActions
import com.udyneos.airftp.ui.AirFtpApp
import com.udyneos.airftp.ui.ComposeUiBridge
import android.app.AlertDialog
import android.content.ClipData
import android.content.ComponentName
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Uri
import android.net.NetworkCapabilities
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.SystemClock
import android.provider.Settings
import android.text.InputType
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import android.util.Base64
import android.widget.FrameLayout
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import rikka.shizuku.Shizuku
import java.io.File
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.InetSocketAddress
import java.net.Socket
import java.security.SecureRandom
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class MainActivity : ComponentActivity() {
    private val ui = ComposeUiBridge()
    private class ApkEntry(
        val label: String, val pkg: String, val ver: String, val verCode: Long, val paths: List<String>,
        val size: Long, val system: Boolean, val minSdk: Int, val targetSdk: Int
    )
    private class DirEntry(val name: String, val size: Long, val isDir: Boolean, val mtime: Long = 0L)
    private class Peer(val name: String, val host: String, val port: Int, val svc: String?) {
        @Volatile var misses = 0
    }
    private class Pane(var path: String, var remote: Boolean) {
        @Volatile var entries: List<DirEntry> = emptyList()
        val ver = AtomicInteger()
        var localPath = path
        var remotePath = "/sdcard"
    }

    private val base = "/sdcard/AirFTP"
    private val trashDir = "/sdcard/AirFTP/.Sampah"

    private val reqShizuku = 1001
    private val reqNearby = 2001
    private val worker = Executors.newSingleThreadExecutor()
    private val paneIo = Executors.newCachedThreadPool()
    private val probeExec = Executors.newSingleThreadScheduledExecutor()
    private var probeJob: ScheduledFuture<*>? = null
    private val prefs by lazy { getSharedPreferences("airftp", MODE_PRIVATE) }
    @Volatile private var myName: String = Build.MODEL ?: "Android"

    @Volatile private var svc: IFileService? = null

    @Volatile private var dark = false
    @Volatile private var blurEnabled = true
    @Volatile private var themeStyle = "modern"
    @Volatile private var compactLayout = false
    @Volatile private var showHidden = false
    @Volatile private var useTrash = true
    @Volatile private var instShizuku = false
    @Volatile private var autoUpdate = true
    @Volatile private var xapkDir = "$base/XAPK"

    @Volatile private var fmPath = "/sdcard"
    @Volatile private var fmRaw: List<DirEntry> = emptyList()
    @Volatile private var fmView: List<DirEntry> = emptyList()
    @Volatile private var fmError = ""
    @Volatile private var fmSort = 0
    @Volatile private var fmAsc = true
    @Volatile private var fmFilter = ""
    private val fmVer = AtomicInteger()
    @Volatile private var clip: List<String> = emptyList()
    @Volatile private var clipCut = false

    @Volatile private var allApps: List<ApkEntry> = emptyList()
    @Volatile private var apkView: List<ApkEntry> = emptyList()
    @Volatile private var apkFilter = ""
    @Volatile private var apkSystem = false
    private val apkQueue = ArrayDeque<String>()

    private val peers = ArrayList<Peer>()
    @Volatile private var paired: Peer? = null
    @Volatile private var pairedPin = ""

    private class Target(val peer: Peer, val pin: String) {
        @Volatile var state = 0
        @Volatile var on = true
    }
    private val targets = ArrayList<Target>()
    private val sendQueue = ArrayList<Target>()
    @Volatile private var qRun = false
    @Volatile private var qCancel = false
    @Volatile private var qTotal = 0
    private val sendList = ArrayList<String>()
    @Volatile private var recvDir = "/sdcard/AirFTP/Terima"
    @Volatile private var allowBrowse = false
    @Volatile private var netReady = false
    @Volatile private var myPort = -1

    private val panes = arrayOf(Pane("/sdcard", false), Pane("/sdcard/Download", false))
    private val bookmarks = ArrayList<String>()

    @Volatile private var bPurpose = 0
    @Volatile private var bPath = "/sdcard"
    @Volatile private var bEntries: List<DirEntry> = emptyList()


    private val nsdh by lazy {
        NsdHelper(this, { n, h, p -> onPeerFound(n, h, p, n) }, { onPeerLost(it) }, { ui.log(it) })
    }

    private fun makeArgs(suffix: String) =
        Shizuku.UserServiceArgs(ComponentName(packageName, FileService::class.java.name))
            .daemon(false)
            .processNameSuffix(suffix)
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)

    private val shizukuWatch = Executors.newSingleThreadScheduledExecutor()
    @Volatile private var curArgs: Shizuku.UserServiceArgs? = null
    @Volatile private var bindingSince = 0L
    @Volatile private var bindFailed = false
    @Volatile private var permAskedAt = 0L
    @Volatile private var legacy = false
    @Volatile private var fbBusy = false
    private val bindTimeoutMs = 8_000L

    private fun shizukuFail(msg: String) {
        bindFailed = true; bindingSince = 0L
        ui.setShizuku(false, msg)
        ui.setShizukuFailed(true)
    }

    private fun resetNet() { myPort = -1; curAddr = ""; curPin = ""; pushNetInfo() }

    private val conn = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            if (binder == null || !binder.pingBinder()) return
            svc = IFileService.Stub.asInterface(binder)
            bindingSince = 0L; bindFailed = false
            ui.setShizukuFailed(false)
            ui.setShizuku(true, "Shizuku terhubung")
            try { svc?.setAllowBrowse(allowBrowse) } catch (_: Throwable) {}
            ui.log("OK     service Shizuku aktif")
            try { svc?.setAllowBrowse(allowBrowse) } catch (_: Throwable) {}
            fmLoad()
            paneLoad(0); paneLoad(1)
        }
        override fun onServiceDisconnected(name: ComponentName?) {
            svc = null
            shizukuFail("Service terputus - ketuk Shizuku Legacy atau Hubungkan Shizuku")
            resetNet()
        }
    }

    private val onBinder = Shizuku.OnBinderReceivedListener {
        bindFailed = false; legacy = false
        shizukuWatch.execute { shizukuTick() }
    }
    private val onDead = Shizuku.OnBinderDeadListener {
        (svc as? ShellFallback)?.die()
        svc = null
        bindingSince = 0L; bindFailed = false; legacy = false
        ui.setShizukuFailed(false)
        ui.setShizuku(false, "Shizuku berhenti - start lagi lewat app Shizuku")
    }
    private val onPerm = Shizuku.OnRequestPermissionResultListener { _, result ->
        if (result == PackageManager.PERMISSION_GRANTED) { bindingSince = 0L; bindFailed = false }
        shizukuWatch.execute { shizukuTick() }
    }

    private val fmCb = object : IProgressCallback.Stub() {
        override fun onProgress(current: String, done: Long, total: Long, bytesPerSec: Double) {
            ui.setFmProgress(true, done, total, bytesPerSec, current)
        }
        override fun onLog(msg: String) { ui.log(msg) }
        override fun onFinish(ok: Boolean, message: String, done: Long, total: Long) {
            ui.setFmProgress(false, done, total, 0.0, "")
            ui.log((if (ok) "OK     " else "ERR    ") + message)
            fmLoad()
        }
    }

    private val apkCb = object : IProgressCallback.Stub() {
        override fun onProgress(current: String, done: Long, total: Long, bytesPerSec: Double) {
            ui.setApkProgress(true, done, total, bytesPerSec, current)
        }
        override fun onLog(msg: String) { ui.log(msg) }
        override fun onFinish(ok: Boolean, message: String, done: Long, total: Long) {
            ui.log((if (ok) "OK     " else "ERR    ") + message)
            val more = synchronized(apkQueue) { apkQueue.isNotEmpty() }
            if (ok && more) worker.execute { sendNextApkChunk() }
            else {
                synchronized(apkQueue) { apkQueue.clear() }
                ui.setApkProgress(false, done, total, 0.0, "")
            }
        }
    }

    private val netCb = object : IProgressCallback.Stub() {
        override fun onProgress(current: String, done: Long, total: Long, bytesPerSec: Double) {
            ui.setNetProgress(true, done, total, bytesPerSec, current)
        }
        override fun onLog(msg: String) { ui.log(msg) }
        override fun onFinish(ok: Boolean, message: String, done: Long, total: Long) {
            ui.setNetProgress(false, done, total, 0.0, "")
            ui.log((if (ok) "OK     " else "ERR    ") + message)
            if (message.startsWith("Server dihentikan")) {
                nsdh.unregister()
                myPort = -1; curAddr = ""; curPin = ""
                pushNetInfo()
            }
        }
    }

    private val ftpCb = object : IProgressCallback.Stub() {
        override fun onProgress(current: String, done: Long, total: Long, bytesPerSec: Double) {
            ui.setFtpProgress(true, done, total, bytesPerSec, current)
        }
        override fun onLog(msg: String) { ui.log(msg) }
        override fun onFinish(ok: Boolean, message: String, done: Long, total: Long) {
            ui.setFtpProgress(false, done, total, 0.0, "")
            ui.log((if (ok) "OK     " else "ERR    ") + message)
            paneLoad(0); paneLoad(1)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        loadSettings()
        ui.setShizuku(false, "Menunggu Shizuku...")
        ui.log("AirFTP v${BuildConfig.VERSION_NAME} siap")
        bookmarks.addAll((prefs.getString("bookmarks", "") ?: "").split("\n").filter { it.isNotEmpty() })
        ui.setBookmarks(bookmarks.toTypedArray())
        pushNetInfo()
        handlePairLink(intent)

        val actions = AirFtpActions(
            dispatch = { cmd -> worker.execute { handle(cmd) } },
            selectTab = { idx ->
                ui.selectTab(idx)
                when (idx) {
                    1 -> worker.execute { fmLoad(); paneLoad(0); paneLoad(1) }
                    2 -> worker.execute { loadApps() }
                }
            },
            dismissTextPrompt = { ui.dismissTextPrompt() },
            dismissConfirmPrompt = { ui.dismissConfirmPrompt() },
            onCopyText = { text, toastMsg ->
                runOnUiThread {
                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("AirFTP", text))
                    Toast.makeText(this, toastMsg, Toast.LENGTH_SHORT).show()
                }
            },
            onToggleApkSystem = { on -> apkSystem = on; ui.setApkSystem(on); worker.execute { applyApps() } },
            onSetFmFilter = { v -> fmFilter = v; fmPublish() },
            onSetApkFilter = { v -> apkFilter = v; worker.execute { applyApps() } }
        )

        setContent {
            val state by ui.state.collectAsState()
            androidx.compose.runtime.LaunchedEffect(state.dark) {
                enableEdgeToEdge(
                    statusBarStyle = if (state.dark)
                        androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    else
                        androidx.activity.SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
                    navigationBarStyle = if (state.dark)
                        androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    else
                        androidx.activity.SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                )
            }
            AirFtpApp(state = state, actions = actions)
        }
        worker.execute { fmLoad(); paneLoad(0); paneLoad(1) }
        worker.execute { loadApps() }
        if (autoUpdate) shizukuWatch.schedule({ checkUpdate(false) }, 4, TimeUnit.SECONDS)

        shizukuWatch.scheduleWithFixedDelay({ shizukuTick() }, 0, 2, TimeUnit.SECONDS)
        Shizuku.addBinderReceivedListenerSticky(onBinder)
        Shizuku.addBinderDeadListener(onDead)
        Shizuku.addRequestPermissionResultListener(onPerm)
        checkNetPerm()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handlePairLink(intent)
    }

    private fun handlePairLink(i: Intent?) {
        val u = i?.data ?: return
        if (i.action != Intent.ACTION_VIEW) return
        i.data = null
        pairFromUri(u)
    }

    private val reqQr = 3001

    private fun scanQr() {
        try {
            @Suppress("DEPRECATION")
            startActivityForResult(Intent(this, QrScannerActivity::class.java), reqQr)
        } catch (t: Throwable) {
            ui.log("ERR pemindai QR gagal dibuka: ${t.message}")
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val text = if (requestCode == reqQr) {
            if (resultCode != RESULT_OK) return
            data?.getStringExtra(QrScannerActivity.EXTRA_QR) ?: return
        } else {
            com.google.zxing.integration.android.IntentIntegrator.parseActivityResult(requestCode, resultCode, data)?.contents
                ?: return
        }
        val u = try { Uri.parse(text) } catch (_: Throwable) { null }
        if (u == null) { ui.log("ERR QR tidak valid"); return }
        pairFromUri(u)
    }

    private fun pairFromUri(u: Uri) {
        if (u.scheme != "airftp" || u.host != "pair") { ui.log("ERR QR tidak valid"); return }
        val host = u.getQueryParameter("h") ?: return
        val port = u.getQueryParameter("p")?.toIntOrNull() ?: return
        val pin = u.getQueryParameter("pin") ?: return
        val name = (u.getQueryParameter("n") ?: "").ifEmpty { host }.take(40)
        if (port !in 1..65535 || !Regex("[0-9]{1,3}(\\.[0-9]{1,3}){3}").matches(host) || !Regex("[0-9]{6}").matches(pin)) {
            ui.log("ERR QR tidak valid"); return
        }
        confirm("Pasangkan dengan $name?", "Alamat $host:$port. Pasangkan hanya dengan perangkat yang kamu kenal.", "Pasangkan") {
            Thread {
                var waited = 0
                while (svc == null && waited < 30_000) { Thread.sleep(250); waited += 250 }
                val s = svc
                if (s == null) { ui.log("ERR Shizuku belum siap"); return@Thread }
                val err = try { s.checkPair(host, port, pin, myName) } catch (t: Throwable) { t.message ?: "error" }
                if (err.isEmpty()) {
                    addTarget(Peer(name, host, port, null), pin)
                    ui.log("OK     pairing dengan $name ($host:$port) lewat QR")
                    ui.selectTab(0)
                } else ui.log("ERR pairing gagal: $err")
            }.start()
        }
    }

    override fun onResume() {
        super.onResume(); checkNetPerm()
        probeJob = probeExec.scheduleWithFixedDelay({ probePeers() }, 5, 5, TimeUnit.SECONDS)
    }
    override fun onPause() {
        probeJob?.cancel(false); probeJob = null
        nsdh.stopDiscovery()
        super.onPause()
    }

    override fun onDestroy() {
        probeExec.shutdownNow(); paneIo.shutdownNow()
        nsdh.stopDiscovery(); nsdh.unregister()
        try { svc?.stopListen() } catch (_: Throwable) {}
        Shizuku.removeBinderReceivedListener(onBinder)
        Shizuku.removeBinderDeadListener(onDead)
        Shizuku.removeRequestPermissionResultListener(onPerm)
        shizukuWatch.shutdownNow()
        curArgs?.let { try { Shizuku.unbindUserService(it, conn, true) } catch (_: Throwable) {} }
        (svc as? ShellFallback)?.die()
        super.onDestroy()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == reqNearby) checkNetPerm()
    }

    private fun shizukuTick() {
        try {
            val s = svc
            if (s != null) {
                if (s.asBinder().pingBinder()) return
                svc = null
                resetNet()
                shizukuFail("Service terputus - ketuk Shizuku Legacy atau Hubungkan Shizuku")
                return
            }
            if (!Shizuku.pingBinder()) {
                bindingSince = 0L
                ui.setShizukuFailed(false)
                ui.setShizuku(false, "Shizuku belum berjalan - buka app Shizuku lalu Start")
                return
            }
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                if (Shizuku.shouldShowRequestPermissionRationale()) {
                    ui.setShizuku(false, "Izin Shizuku ditolak - izinkan AirFTP di app Shizuku (otomatis tersambung)")
                    return
                }
                val now = SystemClock.elapsedRealtime()
                if (now - permAskedAt > 15_000) { permAskedAt = now; Shizuku.requestPermission(reqShizuku) }
                ui.setShizuku(false, "Menunggu izin Shizuku - ketuk Izinkan pada dialog")
                return
            }
            if (legacy || fbBusy || bindFailed) return
            if (bindingSince == 0L) { startBind(); return }
            if (SystemClock.elapsedRealtime() - bindingSince > bindTimeoutMs) {
                curArgs?.let { try { Shizuku.unbindUserService(it, conn, true) } catch (_: Throwable) {} }
                curArgs = null
                ui.log("Shizuku: bind UserService tidak merespons")
                shizukuFail("Bind service Shizuku gagal. Coba Shizuku Legacy, atau Hubungkan Shizuku untuk bind manual.")
            }
        } catch (t: Throwable) {
            shizukuFail("Shizuku error: ${t.message}")
        }
    }

    private fun startLegacy() {
        if (fbBusy) return
        curArgs?.let { try { Shizuku.unbindUserService(it, conn, true) } catch (_: Throwable) {} }
        curArgs = null
        (svc as? ShellFallback)?.die()
        svc = null
        legacy = true; fbBusy = true; bindFailed = false
        ui.setShizukuFailed(false)
        ui.setShizuku(false, "Menyambung lewat Shizuku Legacy (Shizuku.Process)...")
        Thread {
            try {
                val s = ShellFallback.connect(this) { ui.log(it) }
                svc = s
                ui.setShizuku(true, "Shizuku terhubung (mode Legacy)")
                ui.log("OK     service aktif lewat Shizuku Legacy")
                try { s.setAllowBrowse(allowBrowse) } catch (_: Throwable) {}
                fmLoad()
                paneLoad(0); paneLoad(1)
            } catch (t: Throwable) {
                legacy = false
                ui.log("ERR    Shizuku Legacy: ${t.message}")
                shizukuFail("Shizuku Legacy gagal: ${t.message}")
            } finally {
                fbBusy = false
            }
        }.start()
    }

    private fun startBind() {
        curArgs?.let { try { Shizuku.unbindUserService(it, conn, true) } catch (_: Throwable) {} }
        val args = makeArgs("fs")
        curArgs = args
        bindingSince = SystemClock.elapsedRealtime()
        ui.setShizukuFailed(false)
        ui.setShizuku(false, "Menghubungkan service Shizuku...")
        try { Shizuku.bindUserService(args, conn) }
        catch (t: Throwable) { shizukuFail("Gagal bind: ${t.message}") }
    }

    private fun handle(a: String) {
        val p = a.split("|", limit = 4)
        when (p[0]) {
            "CONNECT" -> {
                (svc as? ShellFallback)?.let { it.die(); svc = null }
                legacy = false; bindFailed = false; bindingSince = 0L; permAskedAt = 0L
                shizukuWatch.execute { shizukuTick() }
            }
            "LEGACY" -> shizukuWatch.execute { startLegacy() }
            "OPEN_SHIZUKU" -> runOnUiThread {
                val i = packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
                if (i != null) startActivity(i) else ui.log("ERR app Shizuku tidak ditemukan - pasang dari shizuku.rikka.app")
            }
            "CANCEL", "NET_CANCEL" -> {
                if (qRun) qCancel = true
                synchronized(apkQueue) { apkQueue.clear() }
                Thread { try { svc?.cancel() } catch (_: Throwable) {} }.start()
            }

            "FM" -> fmAction(p[1], p.getOrNull(2))

            "APK" -> apkAction(p[1], p.getOrNull(2))
            "APK_GO" -> {
                val idx = p[3].split(",").filter { it.isNotEmpty() }.map { it.toInt() }
                val flags = p[2].toIntOrNull() ?: 0
                worker.execute { apkBackup(p[1] == "1", flags and 1 != 0, flags and 2 != 0, idx) }
            }

            "SET" -> setPref(p[1], p[2] == "1")
            "THEME" -> { themeStyle = p.getOrNull(1) ?: "modern"; prefs.edit().putString("themeStyle", themeStyle).apply(); pushSettings() }
            "LANG" -> { lang = (p.getOrNull(1) ?: "auto").take(8); prefs.edit().putString("lang", lang).apply(); pushSettings() }
            "SCAN_QR" -> scanQr()
            "HAPTIC" -> runOnUiThread { window.decorView.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS) }
            "PV" -> when (p.getOrNull(1)) {
                "CLOSE" -> closePreviewNow()
                "NEXT" -> showPreview(pvIdx + 1)
                "PREV" -> showPreview(pvIdx - 1)
            }
            "UPD_CHECK" -> checkUpdate(true)
            "SET_NAME" -> askText("Nama perangkat", "nama", false, myName) { v ->
                if (v.isNotEmpty()) { myName = v.take(40); prefs.edit().putString("devName", myName).apply(); pushSettings() }
            }
            "TRASH_OPEN" -> { fmPath = trashDir; fmFilter = ""; worker.execute { try { svc?.mkdir(trashDir) } catch (_: Throwable) {}; fmLoad() }; ui.selectTab(1) }
            "TRASH_EMPTY" -> confirm("Kosongkan tempat sampah?", "Semua isi dihapus permanen.", "Kosongkan") {
                worker.execute {
                    val s = svc ?: return@execute
                    try {
                        val kids = s.list(trashDir).mapNotNull { parseEntry(it) }.map { joinPath(trashDir, it.name) }
                        if (kids.isEmpty()) ui.log("Tempat sampah sudah kosong")
                        else { ui.setFmProgress(true, 0, kids.size.toLong(), 0.0, "Mengosongkan sampah..."); s.deletePaths(kids.toTypedArray(), "", fmCb) }
                    } catch (t: Throwable) { ui.log("ERR sampah: ${t.message}") }
                }
            }

            "NET_PERM" -> netPerm()
            "NET_SCAN" -> { synchronized(peers) { peers.removeAll { it.svc != null } }; publishPeers(); nsdh.startDiscovery() }
            "NET_MANUAL" -> askText("Alamat penerima", "contoh 192.168.1.5:45123", false) { v ->
                val i = v.lastIndexOf(':')
                val port = if (i > 0) v.substring(i + 1).toIntOrNull() else null
                if (port == null) ui.log("ERR format harus IP:port")
                else onPeerFound("Manual", v.substring(0, i), port, null)
            }
            "NET_PAIR" -> pair(p[1].toInt())
            "NET_CLEAR" -> { sendList.clear() }
            "NET_SEND" -> worker.execute { startQueue(false) }
            "NET_RETRY" -> worker.execute { startQueue(true) }
            "NET_TSEL" -> { synchronized(targets) { targets.getOrNull(p[1].toInt())?.let { it.on = !it.on } }; publishTargets() }
            "NET_ACTIVE" -> { val t = synchronized(targets) { targets.getOrNull(p[1].toInt()) }; if (t != null) worker.execute { setActiveTarget(t) } }
            "NET_LISTEN" -> worker.execute { listenNow() }
            "NET_STOP" -> worker.execute { stopListenNow() }
            "NET_DISCONNECT" -> disconnectPeer(p.getOrNull(1)?.toIntOrNull() ?: 0)
            "RX_ON" -> worker.execute { listenNow() }
            "RX_OFF" -> worker.execute { stopListenNow() }
            "RX_BROWSE" -> {
                allowBrowse = p[1] == "1"; prefs.edit().putBoolean("allowBrowse", allowBrowse).apply(); ui.setAllowBrowse(allowBrowse)
                try { svc?.setAllowBrowse(allowBrowse) } catch (_: Throwable) {}
            }

            "FP" -> paneAction(p[1].toInt(), p[2], p.getOrNull(3))
            "FP_XFER" -> {
                val idx = p[3].split(",").filter { it.isNotEmpty() }.map { it.toInt() }
                worker.execute { ftpTransfer(p[1].toInt(), p[2] == "1", idx) }
            }
            "FP_MKDIR" -> {
                val i = p[1].toInt()
                askText("Nama folder baru", "nama folder", false) { name ->
                    if (name.isNotEmpty() && !name.contains('/')) paneIo.execute {
                        try { svc?.mkdir(File(panes[i].path, name).path) } catch (_: Throwable) {}
                        paneLoad(i)
                    }
                }
            }
            "BM" -> {
                val path = a.substringAfter("|")
                if (!bookmarks.remove(path)) bookmarks.add(path)
                prefs.edit().putString("bookmarks", bookmarks.joinToString("\n")).apply()
                ui.setBookmarks(bookmarks.toTypedArray())
            }

            "BPURPOSE" -> {
                bPurpose = p[1].toInt()
                browse(when (bPurpose) {
                    2 -> recvDir.ifEmpty { "/sdcard" }
                    5 -> xapkDir.ifEmpty { "/sdcard" }
                    else -> "/sdcard"
                })
            }
            "BOPEN" -> bEntries.getOrNull(p[1].toInt())?.let { browse(File(bPath, it.name).path) }
            "BUP" -> {
                val parent = File(bPath).parent
                if (parent != null && parent != "/") browse(parent)
            }
            "BGO" -> browse(p[1])
            "BCLOSE" -> closeBrowser()
            "BNEWDIR" -> askText("Nama folder baru", "nama folder", false) { name ->
                if (name.isNotEmpty() && !name.contains('/')) worker.execute {
                    try { svc?.mkdir(File(bPath, name).path) } catch (_: Throwable) {}
                    browse(bPath)
                }
            }
            "BDIR" -> pickDir()
            "BFILES" -> pickFiles(p[1].split(",").filter { it.isNotEmpty() }.map { it.toInt() })
        }
    }

    private fun parseEntry(line: String): DirEntry? {
        val t = line.split("\t")
        if (t.size < 3) return null
        return DirEntry(t.dropLast(2).joinToString("\t"), t[t.size - 2].toLongOrNull() ?: 0, t.last() == "1")
    }

    private fun browse(path: String) = worker.execute {
        val s = svc
        if (s == null) { ui.log("ERR Shizuku belum siap"); return@execute }
        try {
            val list = s.browse(path).mapNotNull { parseEntry(it) }
            bPath = path
            bEntries = list
            ui.setBrowser(true, bPurpose, path,
                list.map { it.name }.toTypedArray(),
                list.map { it.size }.toLongArray(),
                BooleanArray(list.size) { list[it].isDir })
        } catch (t: Throwable) {
            ui.log("ERR browse: ${t.message}")
        }
    }

    private fun closeBrowser() {
        ui.setBrowser(false, 0, "", emptyArray(), LongArray(0), BooleanArray(0))
    }

    private fun pickDir() {
        when (bPurpose) {
            2 -> {
                recvDir = bPath
                prefs.edit().putString("recvDir", recvDir).apply()
                pushNetInfo()
                ui.log("Folder penerimaan: $recvDir")
            }
            5 -> {
                xapkDir = bPath
                prefs.edit().putString("xapkDir", xapkDir).apply()
                pushSettings()
                ui.log("Folder hasil backup: $xapkDir")
            }
        }
        closeBrowser()
    }

    private fun pickFiles(idx: List<Int>) {
        for (i in idx) {
            val e = bEntries.getOrNull(i) ?: continue
            val path = File(bPath, e.name).path
            if (path !in sendList) sendList.add(path)
        }
        publishSendList()
        closeBrowser()
    }

    private fun publishSendList() {
        val items = sendList.map { File(it) }
        ui.setSendList(
            sendList.map { (if (File(it).isDirectory) "[DIR] " else "") + it }.toTypedArray(),
            items.map { if (it.isFile) it.length() else 0L }.toLongArray()
        )
    }

    private fun localIp(): String? {
        try {
            val cm = getSystemService(ConnectivityManager::class.java) ?: return null
            val net = cm.activeNetwork
            val caps = net?.let { cm.getNetworkCapabilities(it) }
            if (caps != null && (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))) {
                cm.getLinkProperties(net)?.linkAddresses?.map { it.address }
                    ?.firstOrNull { it is Inet4Address && !it.isLoopbackAddress }
                    ?.let { return it.hostAddress }
            }
        } catch (_: Throwable) {}
        return try {
            NetworkInterface.getNetworkInterfaces().toList()
                .filter { it.isUp && !it.isLoopback &&
                        listOf("wlan", "ap", "swlan", "eth").any { p -> it.name.startsWith(p) } }
                .flatMap { it.inetAddresses.toList() }
                .firstOrNull { it is Inet4Address && it.isSiteLocalAddress }?.hostAddress
        } catch (_: Throwable) { null }
    }

    private fun checkNetPerm() {
        val ip = localIp()
        val nearby = Build.VERSION.SDK_INT < 33 ||
                checkSelfPermission(Manifest.permission.NEARBY_WIFI_DEVICES) == PackageManager.PERMISSION_GRANTED
        val msg = "Wi-Fi: " + (if (ip != null) "terhubung ($ip)" else "TIDAK terhubung") +
                "\nIzin perangkat sekitar: " + (if (nearby) "OK" else "belum diberikan")
        netReady = ip != null && nearby
        ui.setNetPerm(netReady, msg)
        ensureDiscovery()
    }

    private fun netPerm() = runOnUiThread {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.NEARBY_WIFI_DEVICES) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.NEARBY_WIFI_DEVICES), reqNearby)
        } else if (localIp() == null) {
            try { startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) } catch (_: Throwable) {}
        }
        checkNetPerm()
    }

    private fun display(n: String) = n.removePrefix("AirFTP-")

    private fun onPeerFound(name: String, host: String, port: Int, svcName: String?) {
        if (port == myPort && host == localIp()) return
        synchronized(peers) {
            val old = peers.firstOrNull { it.host == host && it.port == port }
            if (old == null) peers.add(Peer(display(name), host, port, svcName)) else old.misses = 0
        }
        publishPeers()
    }

    private fun onPeerLost(svcName: String) {
        synchronized(peers) { peers.removeAll { it.svc == svcName } }
        publishPeers()
    }

    private fun publishPeers() {
        val names = synchronized(peers) { peers.map { "${it.name}  (${it.host}:${it.port})" } }
        ui.setPeers(names.toTypedArray())
    }

    private fun probePeers() {
        val snapshot = synchronized(peers) { peers.filter { it.svc != null } }
        var changed = false
        for (p in snapshot) {
            val alive = try {
                Socket().use { s ->
                    s.connect(InetSocketAddress(p.host, p.port), 1500)
                    s.soTimeout = 1500
                    s.getInputStream().read() >= 0
                }
            } catch (_: Throwable) { false }
            if (alive) p.misses = 0
            else if (++p.misses >= 2) { synchronized(peers) { peers.remove(p) }; changed = true }
        }
        if (changed) publishPeers()
    }

    private fun ensureDiscovery() {
        if (netReady && !nsdh.isDiscovering) nsdh.startDiscovery()
    }

    @Volatile private var curAddr = ""
    @Volatile private var curPin = ""
    private val listeningNow get() = myPort > 0

    private fun pushNetInfo() = ui.setNetInfo(curAddr, curPin, recvDir, listeningNow, paired?.name ?: "")

    private fun pair(i: Int) {
        val peer = synchronized(peers) { peers.getOrNull(i) } ?: return
        askText("PIN dari ${peer.name}", "6 digit", true) { pin ->
            worker.execute {
                val s = svc
                if (s == null) { ui.log("ERR Shizuku belum siap"); return@execute }
                val err = try { s.checkPair(peer.host, peer.port, pin, myName) } catch (t: Throwable) { t.message ?: "error" }
                if (err.isEmpty()) {
                    addTarget(peer, pin)
                    ui.log("OK     pairing dengan ${peer.name} (${peer.host}:${peer.port})")
                } else {
                    ui.log("ERR pairing gagal: $err")
                }
            }
        }
    }

    private fun addTarget(peer: Peer, pin: String) {
        synchronized(targets) {
            targets.removeAll { it.peer.host == peer.host && it.peer.port == peer.port }
            targets.add(Target(peer, pin))
        }
        paired = peer; pairedPin = pin
        publishTargets(); pushNetInfo()
    }

    private fun publishTargets() {
        val l = synchronized(targets) { targets.toList() }
        val act = l.indexOfFirst { it.peer === paired }
        ui.setTargets(l.map { it.peer.name }.toTypedArray(), IntArray(l.size) { l[it].state },
            BooleanArray(l.size) { l[it].on }, act)
    }

    private fun setActiveTarget(t: Target?) {
        paired = t?.peer; pairedPin = t?.pin ?: ""
        if (panes[1].remote) { panes[1].remote = false; panes[1].path = panes[1].localPath; paneLoad(1) }
        publishTargets(); pushNetInfo()
    }

    private fun startQueue(onlyFailed: Boolean) {
        val s = svc
        if (qRun) return
        val list = synchronized(targets) { targets.filter { it.on && (!onlyFailed || it.state == 3) } }
        if (s == null || list.isEmpty() || sendList.isEmpty()) {
            ui.setNetProgress(false, 0, 0, 0.0, "")
            ui.log("ERR pilih perangkat dan file dulu"); return
        }
        qRun = true; qCancel = false; qTotal = list.size
        list.forEach { it.state = 0 }
        synchronized(sendQueue) { sendQueue.clear(); sendQueue.addAll(list) }
        publishTargets()
        ui.setNetProgress(true, 0, 0, 0.0, "Menyiapkan...")
        runHead(0)
    }

    private fun endQueue() {
        qRun = false
        synchronized(sendQueue) { sendQueue.clear() }
        val l = synchronized(targets) { targets.toList() }
        val ok = l.count { it.state == 2 }; val bad = l.count { it.state == 3 }
        if (l.size > 1 || bad > 0) ui.log("Antrean selesai: $ok berhasil, $bad gagal")
        ui.setNetProgress(false, 0, 0, 0.0, "")
        publishTargets()
    }

    private fun runHead(attempt: Int) {
        val s = svc
        val t = synchronized(sendQueue) { sendQueue.firstOrNull() }
        if (t == null || qCancel || s == null) { endQueue(); return }
        t.state = 1; publishTargets()
        val idx = qTotal - synchronized(sendQueue) { sendQueue.size } + 1
        if (attempt == 0) ui.log("Mengirim ${sendList.size} item ke ${t.peer.name} ($idx/$qTotal)")
        val cb = object : IProgressCallback.Stub() {
            override fun onProgress(current: String, done: Long, total: Long, bytesPerSec: Double) {
                ui.setNetProgress(true, done, total, bytesPerSec, "[$idx/$qTotal] ${t.peer.name}: $current")
            }
            override fun onLog(msg: String) { ui.log(msg) }
            override fun onFinish(ok: Boolean, message: String, done: Long, total: Long) {
                if (!ok && message == "Transfer lain masih berjalan" && attempt < 12 && !qCancel) {
                    Thread { Thread.sleep(350); runHead(attempt + 1) }.start(); return
                }
                ui.log((if (ok) "OK     " else "ERR    ") + t.peer.name + ": " + message)
                t.state = if (ok) 2 else 3
                synchronized(sendQueue) { if (sendQueue.isNotEmpty()) sendQueue.removeAt(0) }
                publishTargets()
                if (qCancel) endQueue() else Thread { Thread.sleep(350); runHead(0) }.start()
            }
        }
        try {
            s.send(t.peer.host, t.peer.port, t.pin, myName, sendList.toTypedArray(), cb)
        } catch (th: Throwable) {
            ui.log("ERR kirim ke ${t.peer.name}: ${th.message}")
            t.state = 3
            synchronized(sendQueue) { if (sendQueue.isNotEmpty()) sendQueue.removeAt(0) }
            publishTargets()
            runHead(0)
        }
    }

    private fun listenNow() {
        val s = svc
        if (s == null) { ui.log("ERR Shizuku belum siap"); return }
        if (recvDir.isEmpty()) { ui.log("ERR pilih folder tujuan dulu"); return }
        try {
            val pin = String.format("%06d", SecureRandom().nextInt(1_000_000))
            val port = s.listen(recvDir, pin, myName, netCb)
            if (port < 0) return
            val ip = localIp() ?: "?"
            myPort = port
            curAddr = "$ip:$port"; curPin = pin
            nsdh.register("AirFTP-$myName", port)
            pushNetInfo()
            ui.log("Menunggu pengirim di $ip:$port - PIN $pin")
        } catch (t: Throwable) {
            ui.log("ERR listen: ${t.message}")
        }
    }

    private fun stopListenNow() {
        try { svc?.stopListen() } catch (_: Throwable) {}
        nsdh.unregister()
        myPort = -1; curAddr = ""; curPin = ""
        pushNetInfo()
        ui.setNetProgress(false, 0, 0, 0.0, "")
    }

    private fun disconnectPeer(i: Int) {
        val t = synchronized(targets) { targets.getOrNull(i)?.also { targets.remove(it) } } ?: return
        if (t.peer === paired) setActiveTarget(synchronized(targets) { targets.lastOrNull() })
        if (synchronized(targets) { targets.isEmpty() }) { sendList.clear(); publishSendList() }
        publishTargets(); pushNetInfo()
    }

    private fun askText(title: String, hint: String, numeric: Boolean, initial: String = "", onOk: (String) -> Unit) {
        ui.showTextPrompt(tr(title), tr(hint), numeric, initial, onOk)
    }

    private fun joinPath(dir: String, name: String) = if (dir.endsWith("/")) dir + name else "$dir/$name"

    private fun paneLoad(i: Int) {
        val p = panes[i]
        val v = p.ver.incrementAndGet()
        val path = p.path
        val remote = p.remote
        paneIo.execute {
            val s = svc
            val peer = paired
            val pin = pairedPin
            var err = ""
            var list: List<DirEntry> = emptyList()
            try {
                if (remote) {
                    if (s == null || peer == null) err = "Belum terhubung ke perangkat lain"
                    else {
                        val r = s.remoteList(peer.host, peer.port, pin, myName, path)
                        if (r.isNotEmpty() && r[0] == "OK") list = r.drop(1).mapNotNull { parseEntry(it) }
                        else err = r.firstOrNull() ?: "Gagal memuat"
                    }
                } else if (s == null) {
                    err = "Shizuku belum siap"
                } else {
                    list = s.browse(path).mapNotNull { parseEntry(it) }
                }
            } catch (t: Throwable) { err = t.message ?: "error" }
            if (p.ver.get() != v) return@execute
            p.entries = list
            ui.setPane(i, path, remote, err,
                list.map { it.name }.toTypedArray(),
                list.map { it.size }.toLongArray(),
                BooleanArray(list.size) { list[it].isDir })
        }
    }

    private fun paneAction(i: Int, op: String, arg: String?) {
        val p = panes[i]
        when (op) {
            "OPEN" -> p.entries.getOrNull(arg?.toIntOrNull() ?: -1)?.takeIf { it.isDir }?.let {
                p.path = joinPath(p.path, it.name); paneLoad(i)
            }
            "UP" -> {
                val parent = File(p.path).parent
                if (parent != null && parent != "/" && !(p.remote && !(parent == "/sdcard" || parent.startsWith("/sdcard/")))) {
                    p.path = parent; paneLoad(i)
                }
            }
            "GO" -> if (!arg.isNullOrEmpty()) { p.path = arg; paneLoad(i) }
            "REF" -> paneLoad(i)
            "SRC" -> if (i == 1) {
                val toRemote = arg == "1" && paired != null
                if (toRemote == p.remote) return
                if (p.remote) p.remotePath = p.path else p.localPath = p.path
                p.remote = toRemote
                p.path = if (toRemote) p.remotePath else p.localPath
                paneLoad(1)
            }
        }
    }

    private fun uniqueName(name: String, used: MutableSet<String>): String {
        var n = name
        if (n in used) {
            val dot = name.lastIndexOf('.')
            val base = if (dot > 0) name.substring(0, dot) else name
            val ext = if (dot > 0) name.substring(dot) else ""
            var k = 1
            while ("$base ($k)$ext" in used) k++
            n = "$base ($k)$ext"
        }
        used.add(n)
        return n
    }

    private fun ftpFail(msg: String) {
        ui.log("ERR    $msg")
        ui.setFtpProgress(false, 0, 0, 0.0, "")
    }

    private fun ftpTransfer(from: Int, move: Boolean, idx: List<Int>) {
        val s = svc ?: return ftpFail("Shizuku belum siap")
        val src = panes[from]
        val dst = panes[1 - from]
        val names = idx.mapNotNull { src.entries.getOrNull(it)?.name }
        if (names.isEmpty()) return ftpFail("Tidak ada item terpilih")
        val peer = paired
        try {
            when {
                !src.remote && !dst.remote -> {
                    val used = dst.entries.map { it.name }.toMutableSet()
                    val srcs = ArrayList<String>(); val dsts = ArrayList<String>()
                    for (n in names) {
                        val full = joinPath(src.path, n)
                        if (dst.path == full || dst.path.startsWith("$full/"))
                            return ftpFail("Tidak bisa menyalin folder ke dalam dirinya sendiri: $n")
                        if (move && src.path == dst.path) return ftpFail("Sumber dan tujuan sama")
                        srcs += full
                        dsts += joinPath(dst.path, if (move) n else uniqueName(n, used))
                    }
                    ui.log("Mulai: ${srcs.size} item, ${if (move) "pindah" else "salin"} ke ${dst.path}")
                    s.start(srcs.toTypedArray(), dsts.toTypedArray(), move, ftpCb)
                }
                peer == null -> ftpFail("Belum terhubung ke perangkat lain")
                !src.remote -> {
                    ui.log("Kirim ${names.size} item ke ${peer.name}:${dst.path}")
                    s.push(peer.host, peer.port, pairedPin, myName,
                        names.map { joinPath(src.path, it) }.toTypedArray(), dst.path, ftpCb)
                }
                else -> {
                    ui.log("Ambil ${names.size} item dari ${peer.name} ke ${dst.path}")
                    s.pull(peer.host, peer.port, pairedPin, myName,
                        names.map { joinPath(src.path, it) }.toTypedArray(), dst.path, ftpCb)
                }
            }
        } catch (t: Throwable) {
            ftpFail("gagal memulai: ${t.message}")
        }
    }

    private fun loadSettings() {
        dark = prefs.getBoolean("dark", false)
        showHidden = prefs.getBoolean("hidden", false)
        useTrash = prefs.getBoolean("trash", true)
        instShizuku = prefs.getBoolean("inst", false)
        lang = prefs.getString("lang", "auto") ?: "auto"
        autoUpdate = prefs.getBoolean("autoupd", true)
        xapkDir = prefs.getString("xapkDir", xapkDir) ?: xapkDir
        myName = prefs.getString("devName", myName) ?: myName
        recvDir = prefs.getString("recvDir", recvDir) ?: recvDir
        allowBrowse = prefs.getBoolean("allowBrowse", false)
        blurEnabled = prefs.getBoolean("blurEnabled", true)
        themeStyle = prefs.getString("themeStyle", "modern") ?: "modern"
        compactLayout = prefs.getBoolean("compactLayout", false)
        ui.setAllowBrowse(allowBrowse)
        pushSettings()
        fmPublish()
    }

    private var lang = "auto"

    private fun sysLang(): String {
        val l = java.util.Locale.getDefault().language.lowercase()
        return if (l == "in") "id" else l
    }

    private fun tr(s: String): String = try { Native.tr(s) } catch (_: Throwable) { s }

    private fun pushSettings() {
        ui.setSettings(dark, showHidden, useTrash, xapkDir, myName, instShizuku, autoUpdate, lang, sysLang())
        ui.setAppearance(blurEnabled, themeStyle, compactLayout)
    }

    private fun setPref(key: String, v: Boolean) {
        val e = prefs.edit()
        when (key) {
            "theme" -> { dark = v; e.putBoolean("dark", v) }
            "blur" -> { blurEnabled = v; e.putBoolean("blurEnabled", v) }
            "compact" -> { compactLayout = v; e.putBoolean("compactLayout", v) }
            "hidden" -> { showHidden = v; e.putBoolean("hidden", v) }
            "trash" -> { useTrash = v; e.putBoolean("trash", v) }
            "inst" -> { instShizuku = v; e.putBoolean("inst", v) }
            "autoupd" -> { autoUpdate = v; e.putBoolean("autoupd", v) }
        }
        e.apply()
        pushSettings()
        if (key == "hidden") fmPublish()
    }

    private fun confirm(title: String, msg: String, yes: String, onYes: () -> Unit) {
        ui.showConfirmPrompt(tr(title), tr(msg), tr(yes), yes.contains("Hapus", true) || yes.contains("Kosong", true), onYes)
    }

    private fun fmt(b: Long): String {
        var v = b.toDouble()
        val u = arrayOf("B", "KB", "MB", "GB", "TB")
        var i = 0
        while (v >= 1024 && i < 4) { v /= 1024; i++ }
        return if (i == 0) "${v.toLong()} B" else String.format("%.2f %s", v, u[i])
    }

    private fun safeName(n: String) = n.replace(Regex("[\\\\/:*?\"<>|\\r\\n]"), "_").trim().take(80).ifEmpty { "app" }

    private fun parseDetailed(line: String): DirEntry? {
        val t = line.split("\t")
        if (t.size < 4) return null
        return DirEntry(t.dropLast(3).joinToString("\t"), t[t.size - 3].toLongOrNull() ?: 0,
            t[t.size - 2] == "1", t.last().toLongOrNull() ?: 0)
    }

    private fun fmLoad() {
        val v = fmVer.incrementAndGet()
        val path = fmPath
        paneIo.execute {
            val s = svc
            var err = ""
            var list: List<DirEntry> = emptyList()
            if (s == null) err = "Shizuku belum siap"
            else try { list = s.listDetailed(path).mapNotNull { parseDetailed(it) } }
            catch (t: Throwable) { err = t.message ?: "error" }
            if (fmVer.get() != v) return@execute
            fmRaw = list
            fmError = err
            fmPublish()
        }
    }

    private fun fmPublish() {
        var l = fmRaw
        if (!showHidden) l = l.filter { !it.name.startsWith(".") }
        if (fmFilter.isNotEmpty()) l = l.filter { it.name.contains(fmFilter, ignoreCase = true) }
        val byName = compareBy<DirEntry> { it.name.lowercase() }
        val cmp: Comparator<DirEntry> = when (fmSort) {
            1 -> compareBy<DirEntry> { it.size }.then(byName)
            2 -> compareBy<DirEntry> { it.mtime }.then(byName)
            3 -> compareBy<DirEntry> { it.name.substringAfterLast('.', "").lowercase() }.then(byName)
            else -> byName
        }
        val sorted = l.sortedWith(compareBy<DirEntry> { !it.isDir }.then(if (fmAsc) cmp else cmp.reversed()))
        fmView = sorted
        ui.setFm(fmPath, fmError, fmFilter, fmSort, fmAsc,
            sorted.map { it.name }.toTypedArray(),
            sorted.map { it.size }.toLongArray(),
            BooleanArray(sorted.size) { sorted[it].isDir },
            sorted.map { it.mtime }.toLongArray())
    }

    private fun selected(arg: String?): List<DirEntry> =
        (arg ?: "").split(",").filter { it.isNotEmpty() }.mapNotNull { it.toIntOrNull()?.let { i -> fmView.getOrNull(i) } }

    private fun fmAction(op: String, arg: String?) {
        when (op) {
            "OPEN" -> fmView.getOrNull(arg?.toIntOrNull() ?: -1)?.takeIf { it.isDir }?.let {
                fmPath = joinPath(fmPath, it.name); fmFilter = ""; fmLoad()
            }
            "UP" -> {
                val parent = File(fmPath).parent
                if (parent != null && parent != "/") { fmPath = parent; fmFilter = ""; fmLoad() }
            }
            "GO" -> if (!arg.isNullOrEmpty()) { fmPath = arg; fmFilter = ""; fmLoad() }
            "REF" -> fmLoad()
            "SORT" -> {
                val k = arg?.toIntOrNull() ?: 0
                if (k == fmSort) fmAsc = !fmAsc else { fmSort = k; fmAsc = true }
                fmPublish()
            }
            "COPY", "CUT" -> {
                val sel = selected(arg)
                if (sel.isEmpty()) return
                clip = sel.map { joinPath(fmPath, it.name) }
                clipCut = op == "CUT"
                ui.setClip(clip.size, clipCut)
                ui.log("Clipboard: ${clip.size} item (${if (clipCut) "potong" else "salin"})")
            }
            "PASTE" -> worker.execute { paste() }
            "DEL" -> deleteItems(selected(arg))
            "REN" -> renameItem(selected(arg).firstOrNull())
            "NEW" -> askText("Folder baru", "nama folder", false) { name ->
                if (name.isNotEmpty() && !name.contains('/')) worker.execute {
                    try { svc?.mkdir(joinPath(fmPath, name)) } catch (_: Throwable) {}
                    fmLoad()
                }
            }
            "PROP" -> showProps(selected(arg))
            "SEND" -> {
                val sel = selected(arg)
                for (e in sel) { val p = joinPath(fmPath, e.name); if (p !in sendList) sendList.add(p) }
                publishSendList()
                if (paired == null) ui.log("${sel.size} item masuk daftar kirim - pairing dulu di tab Wi-Fi")
                else ui.log("${sel.size} item masuk daftar kirim")
                ui.selectTab(0)
            }
            "VIEW" -> selected(arg).firstOrNull()?.takeIf { !it.isDir }?.let { e ->
                stageFiles(listOf(joinPath(fmPath, e.name))) { openFile(it[0]) }
            }
            "PREVIEW" -> selected(arg).firstOrNull()?.takeIf { !it.isDir && isImageName(it.name) }?.let { e ->
                val imgs = fmView.filter { !it.isDir && isImageName(it.name) }
                pvPaths = imgs.map { joinPath(fmPath, it.name) }
                showPreview(imgs.indexOfFirst { it.name == e.name }.coerceAtLeast(0))
            }
            "SHARE" -> selected(arg).filter { !it.isDir }.let { l ->
                if (l.isNotEmpty()) stageFiles(l.map { joinPath(fmPath, it.name) }) { shareFiles(it) }
            }
            "INSTALL" -> selected(arg).firstOrNull()?.takeIf { !it.isDir }?.let { e ->
                val ext = e.name.substringAfterLast('.', "").lowercase()
                if (ext == "xapk" || ext == "apks" || ext == "apkm") {
                    val s = svc ?: return fmFail("Pasang $ext butuh Shizuku")
                    val p = joinPath(fmPath, e.name)
                    ui.setFmProgress(true, 0, 0, 0.0, "Memasang ${e.name}...")
                    worker.execute {
                        try { s.installBundle(p, fmCb) } catch (t: Throwable) { fmFail("gagal memasang: ${t.message}") }
                    }
                } else installApkPath(joinPath(fmPath, e.name))
            }
            "UNZIP" -> selected(arg).firstOrNull()?.takeIf { !it.isDir }?.let { e ->
                val s = svc ?: return fmFail("Shizuku belum siap")
                val z = joinPath(fmPath, e.name); val dst = fmPath
                ui.setFmProgress(true, 0, 0, 0.0, "Mengekstrak ${e.name}...")
                worker.execute {
                    try { s.unzip(z, dst, fmCb) } catch (t: Throwable) { fmFail("gagal mengekstrak: ${t.message}") }
                }
            }
            "ZIP" -> selected(arg).takeIf { it.isNotEmpty() }?.let { sel ->
                val s = svc ?: return fmFail("Shizuku belum siap")
                val base = if (sel.size == 1) sel[0].name.substringBeforeLast('.', sel[0].name) else (fmPath.trimEnd('/').substringAfterLast('/').ifEmpty { "arsip" })
                val srcs = sel.map { joinPath(fmPath, it.name) }.toTypedArray()
                val dst = joinPath(fmPath, "$base.zip")
                ui.setFmProgress(true, 0, 0, 0.0, "Membuat arsip $base.zip...")
                worker.execute {
                    try { s.zip(srcs, dst, fmCb) } catch (t: Throwable) { fmFail("gagal membuat arsip: ${t.message}") }
                }
            }
            "FIND" -> askText("Cari di folder ini", "nama berisi...", false, fmFilter) { v -> fmFilter = v; fmPublish() }
            "FINDX" -> { fmFilter = ""; fmPublish() }
        }
    }

    private fun shareUri(f: File): Uri {
        val base = ShareProvider.root(this).canonicalFile
        val target = f.canonicalFile
        val relPath = if (target.path.startsWith(base.path)) {
            target.relativeTo(base).path
        } else {
            target.name
        }
        val b = Uri.Builder().scheme("content").authority("$packageName.share")
        for (seg in relPath.split("/").filter { it.isNotEmpty() }) b.appendPath(seg)
        return b.build()
    }

    private val stageCb = object : IProgressCallback.Stub() {
        @Volatile var then: ((Boolean) -> Unit)? = null
        @Volatile var fail: (() -> Unit)? = null
        override fun onProgress(current: String, done: Long, total: Long, bytesPerSec: Double) {
            ui.setFmProgress(true, done, total, bytesPerSec, current)
        }
        override fun onLog(msg: String) { ui.log(msg) }
        override fun onFinish(ok: Boolean, message: String, done: Long, total: Long) {
            ui.setFmProgress(false, done, total, 0.0, "")
            if (!ok) ui.log("ERR    menyiapkan file: $message")
            val t = then; then = null
            val f = fail; fail = null
            if (ok) t?.invoke(true) else f?.invoke()
        }
    }

    private var pvPaths: List<String> = emptyList()
    private var pvIdx = 0
    private val pvGen = java.util.concurrent.atomic.AtomicInteger()

    private fun isImageName(n: String) = n.substringAfterLast('.', "").lowercase() in
        setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif")

    private var lastBackAt = 0L

    private fun closePreviewNow() {
        pvGen.incrementAndGet()
        pvPaths = emptyList()
        ui.closePreview()
    }

    private fun showPreview(i: Int) {
        val n = pvPaths.size
        if (n == 0) return
        val idx = ((i % n) + n) % n
        pvIdx = idx
        val p = pvPaths[idx]
        val name = File(p).name
        val gen = pvGen.incrementAndGet()
        ui.setPreview(0, 0, null, name, idx, n, "Memuat...")
        stageFiles(listOf(p), fail = { if (gen == pvGen.get()) ui.setPreview(0, 0, null, name, idx, n, "Gagal memuat gambar") }) { fs ->
            worker.execute {
                if (gen != pvGen.get()) return@execute
                val r = try { decodeForPreview(fs[0]) } catch (t: Throwable) { null }
                if (gen != pvGen.get()) return@execute
                if (r == null) ui.setPreview(0, 0, null, name, idx, n, "Gagal memuat gambar")
                else ui.setPreview(r.first.first, r.first.second, r.second, name, idx, n, "")
            }
        }
    }

    private fun decodeForPreview(f: File): Pair<Pair<Int, Int>, java.nio.ByteBuffer>? {
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeFile(f.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2048) sample *= 2
        var bmp = android.graphics.BitmapFactory.decodeFile(f.path, android.graphics.BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return null
        val orient = try {
            android.media.ExifInterface(f.path).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, android.media.ExifInterface.ORIENTATION_NORMAL)
        } catch (_: Throwable) { 1 }
        val m = android.graphics.Matrix()
        when (orient) {
            2 -> m.postScale(-1f, 1f)
            3 -> m.postRotate(180f)
            4 -> m.postScale(1f, -1f)
            5 -> { m.postRotate(90f); m.postScale(-1f, 1f) }
            6 -> m.postRotate(90f)
            7 -> { m.postRotate(-90f); m.postScale(-1f, 1f) }
            8 -> m.postRotate(-90f)
        }
        if (!m.isIdentity) bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
        if (bmp.config != Bitmap.Config.ARGB_8888) bmp = bmp.copy(Bitmap.Config.ARGB_8888, false)
        val buf = java.nio.ByteBuffer.allocateDirect(bmp.width * bmp.height * 4).order(java.nio.ByteOrder.nativeOrder())
        bmp.copyPixelsToBuffer(buf)
        buf.rewind()
        return (bmp.width to bmp.height) to buf
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (pvPaths.isNotEmpty()) { closePreviewNow(); return }
        val curState = ui.state.value
        if (curState.preview.open) { closePreviewNow(); return }
        if (curState.browser.open) { closeBrowser(); return }
        if (curState.selectedTab != 0) { ui.selectTab(0); return }

        val parent = File(fmPath).parent
        if (fmPath.trimEnd('/') !in setOf("/sdcard", "/storage/emulated/0") && parent != null && parent != "/") {
            fmPath = parent; fmFilter = ""; fmLoad(); return
        }
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastBackAt < 2000) {
            @Suppress("DEPRECATION") super.onBackPressed()
        } else {
            lastBackAt = now
            Toast.makeText(this, tr("Tekan sekali lagi untuk keluar"), Toast.LENGTH_SHORT).show()
        }
    }

    private fun stageFiles(paths: List<String>, fail: (() -> Unit)? = null, then: (List<File>) -> Unit) {
        worker.execute {
            val root = ShareProvider.root(this)
            try { root.listFiles()?.forEach { it.deleteRecursively() } } catch (_: Throwable) {}
            val dir = File(root, System.currentTimeMillis().toString())
            dir.mkdirs()
            val dsts = paths.map { File(dir, File(it).name) }
            val s = svc
            if (s == null) {
                try {
                    paths.forEachIndexed { i, p -> File(p).copyTo(dsts[i], overwrite = true) }
                    runOnUiThread { then(dsts) }
                } catch (t: Throwable) { fmFail("Shizuku belum siap dan file tidak terbaca langsung: ${t.message}"); fail?.invoke() }
                return@execute
            }
            ui.setFmProgress(true, 0, 0, 0.0, "Menyiapkan file...")
            stageCb.then = { runOnUiThread { then(dsts) } }
            stageCb.fail = fail
            try { s.start(paths.toTypedArray(), dsts.map { it.path }.toTypedArray(), false, stageCb) }
            catch (t: Throwable) { stageCb.then = null; stageCb.fail = null; fmFail("gagal menyiapkan file: ${t.message}"); fail?.invoke() }
        }
    }

    private fun openFile(f: File) {
        if (!f.exists() || !f.isFile) {
            ui.log("ERR    file tidak ditemukan: ${f.name}")
            return
        }
        val uri = try { shareUri(f) } catch (t: Throwable) {
            ui.log("ERR    gagal membuka ${f.name}: ${t.message}")
            return
        }
        val candidates = listOf(
            ShareProvider.mimeOf(f.name),
            ShareProvider.fallbackMimeOf(f.name),
            "*/*"
        ).distinct()
        for (mime in candidates) {
            val i = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, mime)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            i.clipData = ClipData.newRawUri(f.name, uri)
            try {
                startActivity(i)
                return
            } catch (_: ActivityNotFoundException) {
                continue
            } catch (_: Throwable) {
                continue
            }
        }
        try {
            val chooser = Intent.createChooser(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, "*/*")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    .also { it.clipData = ClipData.newRawUri(f.name, uri) },
                "Buka ${f.name}"
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(chooser)
        } catch (t: Throwable) {
            ui.log("ERR    tidak ada aplikasi untuk membuka ${f.name}")
        }
    }

    private fun shareFiles(fs: List<File>) {
        val uris = ArrayList(fs.map { shareUri(it) })
        val i = if (uris.size == 1) Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris[0])
        else Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        i.type = if (fs.size == 1) ShareProvider.mimeOf(fs[0].name) else "*/*"
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        i.clipData = ClipData.newRawUri(fs[0].name, uris[0]).also { cd -> for (u in uris.drop(1)) cd.addItem(ClipData.Item(u)) }
        try { startActivity(Intent.createChooser(i, tr("Bagikan lewat")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        catch (_: ActivityNotFoundException) { ui.log("ERR    tidak ada aplikasi untuk berbagi") }
    }

    private val installCb = object : IProgressCallback.Stub() {
        override fun onProgress(current: String, done: Long, total: Long, bytesPerSec: Double) {}
        override fun onLog(msg: String) { ui.log(msg) }
        override fun onFinish(ok: Boolean, message: String, done: Long, total: Long) {
            ui.log((if (ok) "OK     " else "ERR    ") + message)
            runOnUiThread { Toast.makeText(this@MainActivity, tr(message), Toast.LENGTH_LONG).show() }
        }
    }

    private fun installApkPath(path: String, forceShizuku: Boolean = false) {
        val s = svc
        if ((instShizuku || forceShizuku) && s != null) {
            ui.log("Memasang ${File(path).name} lewat Shizuku...")
            worker.execute {
                try { s.installApk(arrayOf(path), installCb) } catch (t: Throwable) { ui.log("ERR    pasang: ${t.message}") }
            }
            return
        }
        if ((instShizuku || forceShizuku) && s == null) ui.log("Shizuku belum siap - memakai installer sistem")
        val inShare = File(path).canonicalPath.startsWith(ShareProvider.root(this).canonicalPath + "/")
        if (inShare) systemInstall(File(path)) else stageFiles(listOf(path)) { systemInstall(it[0]) }
    }

    private fun systemInstall(f: File) {
        try {
            if (!f.exists() || !f.isFile || f.length() == 0L) {
                ui.log("ERR    file APK tidak ditemukan atau rusak")
                return
            }
            if (!packageManager.canRequestPackageInstalls()) {
                ui.log("Izinkan 'pasang aplikasi tak dikenal' untuk AirFTP, lalu pasang lagi")
                try {
                    startActivity(
                        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (_: Throwable) {}
                return
            }
            val uri = shareUri(f)
            val i = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            i.clipData = ClipData.newRawUri(f.name, uri)
            startActivity(i)
        } catch (t: Throwable) {
            ui.log("ERR    gagal membuka installer: ${t.message}")
        }
    }

    private val updating = java.util.concurrent.atomic.AtomicBoolean(false)

    private fun checkUpdate(manual: Boolean) {
        if (!updating.compareAndSet(false, true)) return
        if (manual) ui.setUpdateMsg("Memeriksa pembaruan...")
        Thread {
            try {
                val r = Updater.latest()
                when {
                    r == null -> if (manual) ui.setUpdateMsg("Belum ada rilis di GitHub.")
                    !Updater.isNewer(r.tag, BuildConfig.VERSION_NAME) -> {
                        ui.setUpdateMsg("Sudah versi terbaru (${BuildConfig.VERSION_NAME}); rilis terakhir ${r.tag}.")
                    }
                    else -> {
                        ui.setUpdateMsg("Pembaruan ${r.tag} tersedia.")
                        runOnUiThread { showUpdateDialog(r) }
                    }
                }
            } catch (t: Throwable) {
                if (manual) ui.setUpdateMsg("Gagal memeriksa pembaruan: ${t.message}")
                ui.log("ERR    cek pembaruan: ${t.message}")
            } finally { updating.set(false) }
        }.start()
    }

    private fun showUpdateDialog(r: Updater.Release) {
        val mb = if (r.size > 0) String.format(" (%.1f MB)", r.size / 1048576.0) else ""
        val notes = Updater.plainNotes(r.body).ifEmpty { "(Tidak ada catatan rilis)" }
        val via = if (svc != null) "dipasang lewat Shizuku" else "dipasang lewat installer sistem"
        AlertDialog.Builder(this)
            .setTitle(tr("Pembaruan ${r.tag}"))
            .setMessage(tr("Terpasang") + ": ${BuildConfig.VERSION_NAME}\n" + tr("Ukuran unduhan") + "${mb}, " + tr(via) + ".\n\n" + tr("Yang baru") + ":\n$notes")
            .setPositiveButton(tr("Perbarui")) { _, _ -> downloadAndInstall(r) }
            .setNegativeButton(tr("Nanti"), null)
            .showGlass(dark)
    }

    private fun downloadAndInstall(r: Updater.Release) {
        val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { max = 100 }
        val label = TextView(this).apply { text = "Mengunduh ${r.apkName}..."; setPadding(0, 0, 0, 24) }
        val box = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(48, 32, 48, 8); addView(label); addView(bar)
        }
        val stop = java.util.concurrent.atomic.AtomicBoolean(false)
        val dlg = AlertDialog.Builder(this).setTitle(tr("Memperbarui ke ${r.tag}")).setView(box)
            .setCancelable(false).setNegativeButton(tr("Batal")) { _, _ -> stop.set(true) }.showGlass(dark)
        Thread {
            try {
                val root = ShareProvider.root(this)
                try { root.listFiles()?.forEach { it.deleteRecursively() } } catch (_: Throwable) {}
                val dest = File(root, "update/${r.apkName}")
                var lastUi = 0L
                Updater.download(r, dest, { d, t ->
                    val now = SystemClock.elapsedRealtime()
                    if (now - lastUi > 150) {
                        lastUi = now
                        runOnUiThread {
                            if (t > 0) bar.progress = (d * 100 / t).toInt()
                            label.text = String.format("%.1f / %.1f MB", d / 1048576.0, t / 1048576.0)
                        }
                    }
                }, { stop.get() })
                runOnUiThread { dlg.dismiss(); ui.log("OK     unduhan selesai: ${r.apkName}"); installApkPath(dest.path, forceShizuku = true) }
            } catch (t: Throwable) {
                runOnUiThread { dlg.dismiss() }
                ui.setUpdateMsg("Pembaruan gagal: ${t.message}")
                ui.log("ERR    pembaruan: ${t.message}")
            }
        }.start()
    }

    private fun fmFail(msg: String) {
        ui.log("ERR    $msg")
        ui.setFmProgress(false, 0, 0, 0.0, "")
    }

    private fun paste() {
        val s = svc ?: return fmFail("Shizuku belum siap")
        if (clip.isEmpty()) return
        val dstDir = fmPath
        val used = fmRaw.map { it.name }.toMutableSet()
        val srcs = ArrayList<String>()
        val dsts = ArrayList<String>()
        for (src in clip) {
            val name = File(src).name
            if (dstDir == src || dstDir.startsWith("$src/")) return fmFail("Tidak bisa menempel folder ke dalam dirinya sendiri: $name")
            if (clipCut && File(src).parent == dstDir) { ui.log("Lewati $name: sudah di folder ini"); continue }
            srcs += src
            dsts += joinPath(dstDir, uniqueName(name, used))
        }
        if (srcs.isEmpty()) return
        val cut = clipCut
        ui.setFmProgress(true, 0, 0, 0.0, "Menyiapkan...")
        ui.log("${if (cut) "Pindah" else "Salin"} ${srcs.size} item ke $dstDir")
        try {
            s.start(srcs.toTypedArray(), dsts.toTypedArray(), cut, fmCb)
            if (cut) { clip = emptyList(); ui.setClip(0, false) }
        } catch (t: Throwable) { fmFail("gagal memulai: ${t.message}") }
    }

    private fun deleteItems(sel: List<DirEntry>) {
        if (sel.isEmpty()) return
        val paths = sel.map { joinPath(fmPath, it.name) }
        val permanent = !useTrash || paths.any {
            it.startsWith("/sdcard/Android/data") || it.startsWith("/sdcard/Android/obb") || it.startsWith(trashDir)
        }
        val what = if (sel.size == 1) "\"${sel[0].name}\"" else "${sel.size} item"
        confirm("Hapus $what?",
            if (permanent) "Dihapus permanen dan tidak bisa dikembalikan."
            else "Dipindahkan ke tempat sampah ($trashDir).", "Hapus") {
            worker.execute {
                val s = svc ?: return@execute fmFail("Shizuku belum siap")
                ui.setFmProgress(true, 0, paths.size.toLong(), 0.0, "Menghapus...")
                try { s.deletePaths(paths.toTypedArray(), if (useTrash) trashDir else "", fmCb) }
                catch (t: Throwable) { fmFail("gagal menghapus: ${t.message}") }
            }
        }
    }

    private fun renameItem(e: DirEntry?) {
        if (e == null) return
        askText("Ubah nama", "nama baru", false, e.name) { v ->
            if (v.isEmpty() || v.contains('/') || v == e.name) return@askText
            worker.execute {
                val ok = try { svc?.rename(joinPath(fmPath, e.name), joinPath(fmPath, v)) ?: false } catch (_: Throwable) { false }
                ui.log(if (ok) "OK     ${e.name} -> $v" else "ERR    gagal mengubah nama (nama sudah ada?)")
                fmLoad()
            }
        }
    }

    private fun showProps(sel: List<DirEntry>) {
        if (sel.isEmpty()) return
        worker.execute {
            val s = svc ?: return@execute
            val msg = StringBuilder()
            try {
                if (sel.size == 1) {
                    val e = sel[0]
                    val full = joinPath(fmPath, e.name)
                    val size = if (e.isDir) s.pathSize(full) else e.size
                    msg.append(tr("Nama") + ": ${e.name}\n")
                    msg.append(tr("Lokasi") + ": $fmPath\n")
                    msg.append(tr("Jenis") + ": ${if (e.isDir) tr("Folder") else "File ${e.name.substringAfterLast('.', "").uppercase()}".trim()}\n")
                    msg.append(tr("Ukuran") + ": ${fmt(size)} ($size byte)\n")
                    if (e.mtime > 0) msg.append(tr("Diubah") + ": ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).format(java.util.Date(e.mtime))}")
                } else {
                    val total = sel.sumOf { if (it.isDir) s.pathSize(joinPath(fmPath, it.name)) else it.size }
                    msg.append("${sel.size} item (${sel.count { it.isDir }} folder)\n" + tr("Lokasi") + ": $fmPath\n" + tr("Total ukuran") + ": ${fmt(total)}")
                }
            } catch (t: Throwable) { msg.append(tr("Gagal membaca properti: ${t.message}")) }
            runOnUiThread { AlertDialog.Builder(this).setTitle(tr("Properti")).setMessage(msg.toString()).setPositiveButton("OK", null).showGlass(dark) }
        }
    }

    @Suppress("DEPRECATION")
    private fun loadApps() {
        val pm = packageManager
        val list = pm.getInstalledApplications(0).map { ai ->
            val paths = listOf(ai.sourceDir) + (ai.splitSourceDirs?.toList() ?: emptyList())
            val pi = try { pm.getPackageInfo(ai.packageName, 0) } catch (_: Throwable) { null }
            ApkEntry(pm.getApplicationLabel(ai).toString(), ai.packageName, pi?.versionName ?: "0",
                pi?.longVersionCode ?: 0L, paths, paths.sumOf { File(it).length() },
                ai.flags and ApplicationInfo.FLAG_SYSTEM != 0, ai.minSdkVersion, ai.targetSdkVersion)
        }.sortedBy { it.label.lowercase() }
        allApps = list
        applyApps()
    }

    private fun applyApps() {
        val f = apkFilter
        val v = allApps.filter { (apkSystem || !it.system) &&
                (f.isEmpty() || it.label.contains(f, true) || it.pkg.contains(f, true)) }
        apkView = v
        ui.setApps(f, v.map { it.label }.toTypedArray(),
            v.map { "${it.pkg}  v${it.ver}  ${fmt(it.size)}" }.toTypedArray(),
            v.map { it.size }.toLongArray())
    }

    private fun apkAction(op: String, arg: String?) {
        when (op) {
            "FIND" -> askText("Cari aplikasi", "nama atau paket", false, apkFilter) { v -> apkFilter = v; worker.execute { applyApps() } }
            "FINDX" -> { apkFilter = ""; worker.execute { applyApps() } }
            "SYS" -> { apkSystem = arg == "1"; ui.setApkSystem(apkSystem); worker.execute { applyApps() } }
            "REF", "OPEN" -> worker.execute { loadApps() }
        }
    }

    private fun apkFail(msg: String) {
        ui.log("ERR    $msg")
        ui.setApkProgress(false, 0, 0, 0.0, "")
    }

    private fun apkBackup(xapk: Boolean, withObb: Boolean, withData: Boolean, idx: List<Int>) {
        val s = svc ?: return apkFail("Shizuku belum siap")
        val sel = idx.mapNotNull { apkView.getOrNull(it) }
        if (sel.isEmpty()) return apkFail("Tidak ada aplikasi terpilih")
        try {
            if (!xapk) {
                val srcs = ArrayList<String>(); val dsts = ArrayList<String>()
                for (e in sel) for (path in e.paths) {
                    srcs += path
                    dsts += "$xapkDir/${e.pkg}_${safeName(e.ver)}/${File(path).name}"
                }
                ui.log("Backup APK: ${sel.size} aplikasi (${srcs.size} file) ke $xapkDir")
                s.start(srcs.toTypedArray(), dsts.toTypedArray(), false, apkCb)
            } else {
                ui.log("Backup XAPK: ${sel.size} aplikasi${if (withObb) " (+OBB)" else ""}${if (withData) " (+DATA)" else ""} ke $xapkDir")
                val jobs = sel.map { buildXapkJob(it, withObb, withData) }
                synchronized(apkQueue) { apkQueue.clear(); apkQueue.addAll(jobs) }
                sendNextApkChunk()
            }
        } catch (t: Throwable) { apkFail("gagal memulai: ${t.message}") }
    }

    private fun sendNextApkChunk() {
        val s = svc ?: return apkFail("Shizuku belum siap")
        val chunk = synchronized(apkQueue) {
            val l = ArrayList<String>()
            while (l.size < 15 && apkQueue.isNotEmpty()) l.add(apkQueue.removeFirst())
            l
        }
        if (chunk.isEmpty()) return
        ui.setApkProgress(true, 0, 0, 0.0, "Menyiapkan...")
        try { s.backupXapk(chunk.toTypedArray(), apkCb) } catch (t: Throwable) { apkFail("gagal memulai: ${t.message}") }
    }

    @Suppress("DEPRECATION")
    private fun buildXapkJob(e: ApkEntry, withObb: Boolean, withData: Boolean): String {
        val pm = packageManager
        val perms = try { pm.getPackageInfo(e.pkg, PackageManager.GET_PERMISSIONS).requestedPermissions?.toList() } catch (_: Throwable) { null } ?: emptyList()
        val splitApks = JSONArray()
        val splitIds = JSONArray()
        val apks = JSONArray()
        e.paths.forEachIndexed { i, path ->
            val fileName = File(path).name
            val entry = if (i == 0) "${e.pkg}.apk" else fileName
            val id = if (i == 0) "base" else fileName.removePrefix("split_").removeSuffix(".apk")
            apks.put(JSONObject().put("path", path).put("entry", entry))
            splitApks.put(JSONObject().put("file", entry).put("id", id))
            if (i > 0) splitIds.put(id)
        }
        val manifest = JSONObject()
            .put("xapk_version", 2)
            .put("package_name", e.pkg)
            .put("name", e.label)
            .put("version_code", e.verCode.toString())
            .put("version_name", e.ver)
            .put("min_sdk_version", e.minSdk.toString())
            .put("target_sdk_version", e.targetSdk.toString())
            .put("permissions", JSONArray(perms))
            .put("icon", "icon.png")
            .put("split_configs", splitIds)
            .put("split_apks", splitApks)
        return JSONObject()
            .put("out", "$xapkDir/${safeName(e.label)}_${safeName(e.ver)}.xapk")
            .put("obb", withObb)
            .put("data", withData)
            .put("icon_b64", iconB64(e.pkg))
            .put("manifest", manifest)
            .put("apks", apks)
            .toString()
    }

    private fun iconB64(pkg: String): String = try {
        val sz = 128
        val dr = packageManager.getApplicationIcon(pkg)
        val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        dr.setBounds(0, 0, sz, sz)
        dr.draw(Canvas(bmp))
        val bos = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, bos)
        Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP)
    } catch (_: Throwable) { "" }
}
