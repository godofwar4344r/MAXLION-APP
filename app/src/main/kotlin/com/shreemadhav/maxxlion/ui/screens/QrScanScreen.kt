package com.shreemadhav.maxxlion.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.shreemadhav.maxxlion.ui.components.MaxxlionBrandLockup
import com.shreemadhav.maxxlion.ui.components.MaxxlionCurtainSheet
import com.shreemadhav.maxxlion.ui.components.MaxxlionStatusPill
import com.shreemadhav.maxxlion.ui.theme.MaxxlionEmerald
import com.shreemadhav.maxxlion.ui.theme.MaxxlionFlame
import com.shreemadhav.maxxlion.ui.theme.MaxxlionFlameOrange
import com.shreemadhav.maxxlion.ui.theme.MaxxlionIcons
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightBorder
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightMuted
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightSub
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidian
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidianCard
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidianRule
import com.shreemadhav.maxxlion.ui.theme.PlusJakartaSansFontFamily
import com.shreemadhav.maxxlion.ui.theme.SpaceGroteskFontFamily
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Page 2 — Connect Device: REAL offline CameraX + ZXing live QR scanner OR direct Inverter Wi-Fi!
 */
@Composable
fun QrScanScreen(
    isBusy: Boolean,
    errorMessage: String?,
    onUnitPaired: (deviceId: String) -> Unit,
    onConnectWifi: () -> Unit,
    onOpenWifiSettings: () -> Unit,
    onBack: (() -> Unit)? = null,
    onSignOut: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var manualUnitId by rememberSaveable { mutableStateOf("") }
    var inputError by rememberSaveable { mutableStateOf<String?>(null) }
    var lastScanned by rememberSaveable { mutableStateOf<String?>(null) }
    val alreadyTriggered = remember { AtomicBoolean(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val transition = rememberInfiniteTransition(label = "qr_scan")
    val laserY by transition.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.86f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "qr_laser"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaxxlionObsidian)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(MaxxlionIcons.ArrowBack, contentDescription = "Back", tint = Color(0xFFFCFDFF))
                        }
                    }
                    MaxxlionBrandLockup(large = false)
                }
                MaxxlionStatusPill(
                    label = if (lastScanned != null) "QR FOUND" else "CAMERA QR",
                    dotColor = if (lastScanned != null) MaxxlionEmerald else MaxxlionFlame,
                    bgColor = if (lastScanned != null) Color(0xFF121A17) else Color(0xFF1C1010)
                )
            }
            HorizontalDivider(color = MaxxlionObsidianRule)

            // Real CameraX Live QR Preview inside Corner-Tick Frame
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(254.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaxxlionObsidianCard)
                ) {
                    if (hasCameraPermission) {
                        RealCameraQrPreview(
                            onCodeDecoded = { code ->
                                if (alreadyTriggered.compareAndSet(false, true)) {
                                    lastScanned = code
                                    onUnitPaired(code)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(20.dp)
                        ) {
                            Icon(
                                imageVector = MaxxlionIcons.QrCode,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.35f),
                                modifier = Modifier.size(64.dp)
                            )
                            Text(
                                text = "Camera permission needed to scan QR stickers.",
                                fontSize = 12.5.sp,
                                color = Color.White.copy(alpha = 0.72f),
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = MaxxlionFlame, contentColor = Color.White)
                            ) {
                                Text("Enable Camera", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    // Corner-tick overlay + animated laser scan line
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val inset = 18.dp.toPx()
                        val corner = 28.dp.toPx()
                        val stroke = 3.2.dp.toPx()
                        val c = if (lastScanned != null) MaxxlionEmerald else Color.White.copy(alpha = 0.92f)
                        val left = inset
                        val top = inset
                        val right = size.width - inset
                        val bottom = size.height - inset

                        drawLine(c, Offset(left, top), Offset(left + corner, top), stroke)
                        drawLine(c, Offset(left, top), Offset(left, top + corner), stroke)
                        drawLine(c, Offset(right, top), Offset(right - corner, top), stroke)
                        drawLine(c, Offset(right, top), Offset(right, top + corner), stroke)
                        drawLine(c, Offset(left, bottom), Offset(left + corner, bottom), stroke)
                        drawLine(c, Offset(left, bottom), Offset(left, bottom - corner), stroke)
                        drawLine(c, Offset(right, bottom), Offset(right - corner, bottom), stroke)
                        drawLine(c, Offset(right, bottom), Offset(right, bottom - corner), stroke)

                        if (hasCameraPermission && lastScanned == null) {
                            val ly = top + (bottom - top) * laserY
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    listOf(Color.Transparent, MaxxlionFlame, MaxxlionFlameOrange, MaxxlionFlame, Color.Transparent)
                                ),
                                start = Offset(left + 6.dp.toPx(), ly),
                                end = Offset(right - 6.dp.toPx(), ly),
                                strokeWidth = 3.dp.toPx()
                            )
                        }
                    }
                }

                Text(
                    text = if (lastScanned != null) {
                        "Scanned: $lastScanned — pairing unit…"
                    } else {
                        "Point your camera at the QR sticker on your MAXXLION unit."
                    },
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 13.sp,
                    color = if (lastScanned != null) MaxxlionEmerald else Color.White.copy(alpha = 0.68f),
                    textAlign = TextAlign.Center
                )
            }
        }

        // White Rising Curtain Sheet: Wi-Fi Connect + Manual Serial Fallback
        MaxxlionCurtainSheet(modifier = Modifier.navigationBarsPadding()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 26.dp, bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column {
                    Text(
                        text = "Connect your unit",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        letterSpacing = (-0.5).sp,
                        color = MaxxlionObsidian
                    )
                    Text(
                        text = "Scan with the live camera above, connect over Wi-Fi, or enter the unit ID.",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 12.8.sp,
                        color = MaxxlionLightMuted
                    )
                }

                // Direct Inverter Wi-Fi option
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onConnectWifi,
                        enabled = !isBusy,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = MaxxlionFlame, contentColor = Color.White),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Icon(MaxxlionIcons.Wifi, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(7.dp))
                        Text("Connect Wi-Fi", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenWifiSettings,
                        shape = CircleShape,
                        border = BorderStroke(1.2.dp, MaxxlionLightBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaxxlionObsidian),
                        modifier = Modifier.height(50.dp)
                    ) {
                        Text("Settings", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0x17080D10))
                    Text("or enter ID", fontSize = 11.5.sp, color = Color(0xFF8A939E))
                    HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0x17080D10))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = manualUnitId,
                        onValueChange = {
                            manualUnitId = it.uppercase()
                            inputError = null
                        },
                        placeholder = { Text("Unit ID (e.g. ML-260519)", color = MaxxlionLightSub, fontSize = 13.sp) },
                        leadingIcon = { Icon(MaxxlionIcons.QrCode, null, tint = MaxxlionLightSub, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = lightFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val clean = manualUnitId.trim()
                            if (clean.length < 4) {
                                inputError = "Enter at least 4 characters."
                            } else {
                                onUnitPaired(clean)
                            }
                        },
                        enabled = !isBusy,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = MaxxlionObsidian, contentColor = Color.White),
                        modifier = Modifier.height(52.dp)
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Text("Pair", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                val err = inputError ?: errorMessage
                if (err != null) {
                    Text(err, fontSize = 12.sp, color = MaxxlionFlame)
                }

                if (onSignOut != null) {
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaxxlionLightBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaxxlionLightMuted),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Text("Switch Account", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun RealCameraQrPreview(
    onCodeDecoded: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val reader = remember {
        MultiFormatReader().apply {
            setHints(
                mapOf(
                    DecodeHintType.POSSIBLE_FORMATS to listOf(
                        BarcodeFormat.QR_CODE,
                        BarcodeFormat.CODE_128,
                        BarcodeFormat.DATA_MATRIX
                    ),
                    DecodeHintType.TRY_HARDER to true
                )
            )
        }
    }
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(lifecycleOwner) {
        val future = ProcessCameraProvider.getInstance(context)
        val mainExecutor = ContextCompat.getMainExecutor(context)
        future.addListener({
            runCatching {
                val cameraProvider = future.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { imgAnalysis ->
                        imgAnalysis.setAnalyzer(executor) { imageProxy ->
                            try {
                                val plane = imageProxy.planes.firstOrNull() ?: return@setAnalyzer
                                val buffer = plane.buffer
                                val bytes = ByteArray(buffer.remaining())
                                buffer.get(bytes)
                                val source = PlanarYUVLuminanceSource(
                                    bytes,
                                    imageProxy.width,
                                    imageProxy.height,
                                    0,
                                    0,
                                    imageProxy.width,
                                    imageProxy.height,
                                    false
                                )
                                val bitmap = BinaryBitmap(HybridBinarizer(source))
                                val decoded = reader.decodeWithState(bitmap)?.text?.trim()
                                if (!decoded.isNullOrBlank()) {
                                    mainExecutor.execute { onCodeDecoded(decoded) }
                                }
                            } catch (_: Exception) {
                                // No barcode in this frame
                            } finally {
                                reader.reset()
                                imageProxy.close()
                            }
                        }
                    }
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis
                )
            }
        }, mainExecutor)

        onDispose {
            runCatching { future.get().unbindAll() }
            executor.shutdown()
        }
    }

    AndroidView(factory = { previewView }, modifier = modifier)
}
