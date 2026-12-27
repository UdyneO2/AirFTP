package com.udyneos.airftp

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeCallback
import com.journeyapps.barcodescanner.BarcodeResult
import com.journeyapps.barcodescanner.DecoratedBarcodeView
import com.journeyapps.barcodescanner.DefaultDecoderFactory
import com.journeyapps.barcodescanner.camera.CameraSettings
import com.udyneos.airftp.ui.components.IconChipButton
import com.udyneos.airftp.ui.components.PressableCardButton
import com.udyneos.airftp.ui.icons.AppIcons
import com.udyneos.airftp.ui.theme.AirFtpTheme
import com.udyneos.airftp.ui.theme.MotionTokens

class QrScannerActivity : ComponentActivity() {
    companion object {
        const val EXTRA_QR = "qr"
    }

    private var barcodeView: DecoratedBarcodeView? = null
    private var hasCamera by mutableStateOf(false)
    private var torchOn by mutableStateOf(false)
    private var delivered = false

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCamera = granted
        if (granted) {
            barcodeView?.post { barcodeView?.resume() }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        hasCamera = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasCamera) {
            permLauncher.launch(Manifest.permission.CAMERA)
        }

        setContent {
            AirFtpTheme(darkTheme = true) {
                QrScannerScreen(
                    hasCamera = hasCamera,
                    torchOn = torchOn,
                    onBack = { finish() },
                    onToggleTorch = {
                        torchOn = !torchOn
                        if (torchOn) barcodeView?.setTorchOn() else barcodeView?.setTorchOff()
                    },
                    onRequestPermission = { permLauncher.launch(Manifest.permission.CAMERA) },
                    onAttachView = { view ->
                        barcodeView = view
                        if (hasCamera) {
                            view.post { view.resume() }
                        }
                    },
                    onResult = { value ->
                        if (!delivered && value.isNotBlank()) {
                            delivered = true
                            setResult(Activity.RESULT_OK, Intent().putExtra(EXTRA_QR, value))
                            finish()
                        }
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (hasCamera) {
            barcodeView?.post { barcodeView?.resume() }
        }
    }

    override fun onPause() {
        barcodeView?.pause()
        super.onPause()
    }
}

@Composable
private fun QrScannerScreen(
    hasCamera: Boolean,
    torchOn: Boolean,
    onBack: () -> Unit,
    onToggleTorch: () -> Unit,
    onRequestPermission: () -> Unit,
    onAttachView: (DecoratedBarcodeView) -> Unit,
    onResult: (String) -> Unit
) {
    val colors = AirFtpTheme.colors
    val lifecycleOwner = LocalLifecycleOwner.current
    var viewRef by remember { mutableStateOf<DecoratedBarcodeView?>(null) }

    DisposableEffect(lifecycleOwner, viewRef, hasCamera) {
        val view = viewRef
        val observer = LifecycleEventObserver { _, event ->
            if (view == null) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (hasCamera) view.post { view.resume() }
                Lifecycle.Event.ON_PAUSE -> view.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (view != null && hasCamera) {
            view.post { view.resume() }
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            view?.pause()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (hasCamera) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val view = LayoutInflater.from(ctx)
                        .inflate(R.layout.view_qr_scanner, null, false) as DecoratedBarcodeView
                    view.apply {
                        barcodeView.cameraSettings = CameraSettings().apply {
                            requestedCameraId = 0
                            isAutoFocusEnabled = true
                        }
                        barcodeView.decoderFactory =
                            DefaultDecoderFactory(listOf(BarcodeFormat.QR_CODE))
                        statusView.visibility = View.GONE
                        viewFinder.visibility = View.GONE
                        decodeContinuous(object : BarcodeCallback {
                            override fun barcodeResult(result: BarcodeResult?) {
                                val text = result?.text ?: return
                                onResult(text)
                            }
                        })
                        viewRef = this
                        onAttachView(this)
                    }
                }
            )

            // Scrim with guaranteed transparent rounded cutout (Offscreen layer + BlendMode.Clear)
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            ) {
                val frameSize = size.minDimension * 0.66f
                val left = (size.width - frameSize) / 2f
                val top = (size.height - frameSize) / 2f - size.height * 0.04f
                val right = left + frameSize
                val bottom = top + frameSize
                val corner = 24.dp.toPx()

                drawRect(Color(0x990D1117))
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(left, top),
                    size = Size(frameSize, frameSize),
                    cornerRadius = CornerRadius(corner, corner),
                    blendMode = BlendMode.Clear
                )

                val bracket = 28.dp.toPx()
                val stroke = 3.dp.toPx()
                val accent = Color(0xFF38BDF8)

                // Top-left
                drawLine(accent, Offset(left, top + bracket), Offset(left, top + corner * 0.35f), stroke, StrokeCap.Round)
                drawLine(accent, Offset(left + corner * 0.35f, top), Offset(left + bracket, top), stroke, StrokeCap.Round)
                // Top-right
                drawLine(accent, Offset(right - bracket, top), Offset(right - corner * 0.35f, top), stroke, StrokeCap.Round)
                drawLine(accent, Offset(right, top + corner * 0.35f), Offset(right, top + bracket), stroke, StrokeCap.Round)
                // Bottom-left
                drawLine(accent, Offset(left, bottom - bracket), Offset(left, bottom - corner * 0.35f), stroke, StrokeCap.Round)
                drawLine(accent, Offset(left + corner * 0.35f, bottom), Offset(left + bracket, bottom), stroke, StrokeCap.Round)
                // Bottom-right
                drawLine(accent, Offset(right - bracket, bottom), Offset(right - corner * 0.35f, bottom), stroke, StrokeCap.Round)
                drawLine(accent, Offset(right, bottom - corner * 0.35f), Offset(right, bottom - bracket), stroke, StrokeCap.Round)
            }
        } else {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Izin kamera diperlukan",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Aktifkan akses kamera untuk memindai QR pasangan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF94A3B8),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                PressableCardButton(onClick = onRequestPermission) {
                    Text("Izinkan Kamera", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconChipButton(
                icon = AppIcons.Back,
                contentDescription = "Kembali",
                onClick = onBack,
                tint = Color.White,
                containerColor = Color(0xAA161B22),
                borderColor = Color(0x55FFFFFF)
            )
            Text(
                text = "Pindai QR",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )
            if (hasCamera) {
                IconChipButton(
                    icon = AppIcons.Sun,
                    contentDescription = if (torchOn) "Matikan senter" else "Nyalakan senter",
                    onClick = onToggleTorch,
                    tint = if (torchOn) colors.warning else Color.White,
                    containerColor = if (torchOn) colors.warningSoft else Color(0xAA161B22),
                    borderColor = Color(0x55FFFFFF)
                )
            } else {
                Spacer(modifier = Modifier.size(40.dp))
            }
        }

        // Bottom hint pill
        if (hasCamera) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 40.dp)
                    .clip(RoundedCornerShape(MotionTokens.InnerRadius))
                    .background(Color(0xCC161B22))
                    .border(MotionTokens.BorderWidth, Color(0x33FFFFFF), RoundedCornerShape(MotionTokens.InnerRadius))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Arahkan ke kode QR perangkat penerima",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White
                )
            }
        }
    }
}
