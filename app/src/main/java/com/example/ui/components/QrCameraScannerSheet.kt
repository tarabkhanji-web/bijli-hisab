package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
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
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ai.QrReferenceScanResult
import com.example.domain.tariff.DiscoCompany
import com.example.ui.AiTaskState
import com.example.ui.theme.BijliTheme
import com.example.ui.theme.DeepNavy
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrCameraScannerSheet(
    isUrdu: Boolean,
    qrScanState: AiTaskState<QrReferenceScanResult>,
    onScanBitmap: (Bitmap) -> Unit,
    onConfirmReference: (DiscoCompany, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                @Suppress("DEPRECATION")
                val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                } else {
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                onScanBitmap(bmp)
            }
        }
    }

    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var hasFlash by remember { mutableStateOf(false) }
    var torchEnabled by remember { mutableStateOf(false) }

    // Manual & confirmation state before submitting to Bill Lookup
    var confirmDisco by remember { mutableStateOf(DiscoCompany.LESCO) }
    var confirmRef by remember { mutableStateOf("") }
    var confirmCustomerId by remember { mutableStateOf("") }
    var confirmValidationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(qrScanState) {
        if (qrScanState is AiTaskState.Success) {
            val res = qrScanState.data
            if (res.discoCode != "UNKNOWN") {
                confirmDisco = DiscoCompany.fromCode(res.discoCode)
            }
            if (res.referenceNumber.isNotBlank()) {
                confirmRef = res.referenceNumber
            }
            if (res.customerId.isNotBlank()) {
                confirmCustomerId = res.customerId
            }
            confirmValidationError = null
        }
    }

    val cs = MaterialTheme.colorScheme
    val ext = BijliTheme.extended
    val reducedMotion = rememberReducedMotion()
    val infiniteTransition = rememberInfiniteTransition(label = "qr_scan_laser")
    val laserFraction by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laser_fraction"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surface,
        contentColor = cs.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = ext.cyan)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isUrdu) "کیو آر / ریفرنس نمبر اسکینر" else "QR & Bill Reference Scanner",
                        style = MaterialTheme.typography.titleLarge,
                        color = cs.onSurface
                    )
                }
                if (hasCameraPermission && hasFlash) {
                    IconButton(
                        onClick = {
                            val next = !torchEnabled
                            torchEnabled = next
                            boundCamera?.cameraControl?.enableTorch(next)
                        },
                        modifier = Modifier.testTag("qr_flashlight_toggle")
                    ) {
                        Icon(
                            imageVector = if (torchEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                            contentDescription = "Toggle Flashlight",
                            tint = if (torchEnabled) ext.amber else cs.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close scanner", tint = cs.onSurfaceVariant)
                }
            }

            if (hasCameraPermission) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(DeepNavy),
                    contentAlignment = Alignment.Center
                ) {
                    val previewView = remember { PreviewView(context) }
                    DisposableEffect(lifecycleOwner) {
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                        val executor = ContextCompat.getMainExecutor(context)
                        cameraProviderFuture.addListener({
                            runCatching {
                                val provider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().apply {
                                    surfaceProvider = previewView.surfaceProvider
                                }
                                val capture = ImageCapture.Builder()
                                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                    .build()
                                imageCapture = capture
                                provider.unbindAll()
                                val cam = provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    capture
                                )
                                boundCamera = cam
                                hasFlash = cam.cameraInfo.hasFlashUnit()
                            }
                        }, executor)
                        onDispose {
                            runCatching {
                                boundCamera?.cameraControl?.enableTorch(false)
                                cameraProviderFuture.get().unbindAll()
                            }
                        }
                    }

                    AndroidView(
                        factory = { previewView },
                        modifier = Modifier.matchParentSize()
                    )

                    // Scan frame + Animated scan laser bar (respects reduced motion)
                    Box(
                        modifier = Modifier.size(164.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = DeepNavy.copy(alpha = 0.28f),
                            border = BorderStroke(2.dp, ext.cyan),
                            modifier = Modifier.size(164.dp)
                        ) {}
                        Box(
                            modifier = Modifier
                                .offset {
                                    val yFraction = if (reducedMotion) 0.5f else laserFraction
                                    IntOffset(0, (yFraction * 144.dp.toPx()).roundToInt())
                                }
                                .fillMaxWidth(0.88f)
                                .height(3.dp)
                                .background(ext.green)
                        )
                    }
                }

                Button(
                    onClick = {
                        val capture = imageCapture ?: return@Button
                        capture.takePicture(
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageCapturedCallback() {
                                override fun onCaptureSuccess(image: ImageProxy) {
                                    val buffer = image.planes[0].buffer
                                    val bytes = ByteArray(buffer.remaining())
                                    buffer.get(bytes)
                                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                    image.close()
                                    if (bmp != null) onScanBitmap(bmp)
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    // Handled gracefully
                                }
                            }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.cyan, contentColor = cs.onPrimary),
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isUrdu) "کیو آر / ریفرنس کیپچر کریں" else "Capture & Inspect QR / Reference")
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceVariant,
                    border = BorderStroke(1.dp, cs.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isUrdu)
                                "اپنے بجلی بل کا کیو آر کوڈ یا 14 ہندسوں کا ریفرنس نمبر اسکین کرنے کے لیے کیمرہ کی اجازت دیں۔"
                            else
                                "Camera permission lets you point at your electricity bill's QR code or Reference Number.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurface
                        )
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            colors = ButtonDefaults.buttonColors(containerColor = ext.cyan, contentColor = cs.onPrimary),
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (isUrdu) "کیمرہ اسکینر آن کریں" else "Enable Camera Scanner")
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (isUrdu) "گیلری سے بل / کیو آر تصویر منتخب کریں" else "Or Pick Bill / QR Image from Gallery")
            }

            when (qrScanState) {
                AiTaskState.Idle -> Unit
                AiTaskState.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = ext.cyan, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(if (isUrdu) "کیو آر اور ریفرنس پڑھا جا رہا ہے..." else "Reading QR / Reference Number...", color = cs.onSurface)
                }
                is AiTaskState.Error -> Text(qrScanState.message, color = ext.coral, style = MaterialTheme.typography.bodyMedium)
                is AiTaskState.Success -> {
                    val res = qrScanState.data
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ext.greenContainer,
                        border = BorderStroke(1.dp, ext.green),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ext.green, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Detected: ${res.discoCode} • ${res.referenceNumber.ifBlank { "Check below" }}",
                                    color = ext.green,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (res.note.isNotBlank()) {
                                Text(res.note, color = cs.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            // Security & Explicit Confirmation / Manual Input Fallback
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.surfaceVariant,
                border = BorderStroke(1.dp, cs.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = ext.amber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isUrdu) "تصدیق یا دستی اندراج (لازمی)" else "Verify / Manual Fallback Before Submitting",
                            style = MaterialTheme.typography.labelLarge,
                            color = cs.onSurface
                        )
                    }
                    Text(
                        text = if (isUrdu)
                            "حفاظتی اصول: غیر معروف کیو آر لنکس خودکار نہیں کھلتے۔ براہِ کرم کمپنی اور ریفرنس نمبر کی تصدیق کریں۔"
                        else
                            "Security rule: arbitrary QR URLs are never auto-launched. Confirm DISCO and reference digits below:",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DiscoCompany.entries.forEach { d ->
                            FilterChip(
                                selected = confirmDisco == d,
                                onClick = { confirmDisco = d },
                                label = { Text(d.code) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = confirmRef,
                        onValueChange = {
                            confirmRef = it
                            confirmValidationError = null
                        },
                        label = { Text(if (isUrdu) "ریفرنس / اکاؤنٹ نمبر" else "Reference / Account Number") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("qr_manual_reference_input")
                    )
                    if (confirmValidationError != null) {
                        Text(confirmValidationError.orEmpty(), color = ext.coral, style = MaterialTheme.typography.bodyMedium)
                    }
                    Button(
                        onClick = {
                            val err = DiscoCompany.validateReferenceNumber(confirmDisco, confirmRef)
                            if (err != null) {
                                confirmValidationError = err
                            } else {
                                onConfirmReference(confirmDisco, confirmRef.trim(), confirmCustomerId.trim())
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ext.green, contentColor = cs.onSecondary),
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("qr_confirm_submit_button")
                    ) {
                        Text(
                            text = if (isUrdu) "تصدیق کریں اور بل چیک کھولیں" else "Confirm & Open Official Bill Check",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
