package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.audio.ChimePlayer
import com.example.data.local.DialysisSessionEntity
import com.example.ocr.FreseniusOcrParser
import com.example.ocr.ParsedDialysisReadout
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionTitleRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrandCyanGlow
import com.example.ui.theme.BrandEmeraldGlow
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
fun OcrScannerScreen(
    sessions: List<DialysisSessionEntity>,
    chimeVolume: Float,
    onSaveSession: (DialysisSessionEntity) -> Unit,
    onDeleteSession: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraActive by rememberSaveable { mutableStateOf(false) }
    var autoCaptureEnabled by rememberSaveable { mutableStateOf(true) }
    var useFrontCamera by rememberSaveable { mutableStateOf(false) }
    var torchEnabled by rememberSaveable { mutableStateOf(false) }
    var liveReadout by remember { mutableStateOf<ParsedDialysisReadout?>(null) }
    var pendingReviewReadout by remember { mutableStateOf<ParsedDialysisReadout?>(null) }
    var scanStatusMessage by remember {
        mutableStateOf("Point camera at a Fresenius dialysis screen — auto-captures like a QR code")
    }

    val recognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    DisposableEffect(Unit) {
        onDispose { recognizer.close() }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
        if (granted) cameraActive = true
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            try {
                val image = InputImage.fromFilePath(context, uri)
                recognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        val parsed = FreseniusOcrParser.parseDialysisMachineText(visionText.text)
                        liveReadout = parsed
                        pendingReviewReadout = parsed
                        ChimePlayer.playNotificationChime(context, chimeVolume)
                    }
                    .addOnFailureListener {
                        scanStatusMessage = "Could not read text from image. Try a clearer photo."
                    }
            } catch (e: Exception) {
                scanStatusMessage = "Error loading image: ${e.localizedMessage}"
            }
        }
    }

    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val horizontalPad = ((maxWidth - 920.dp) / 2f).coerceAtLeast(16.dp)
        val isWideLandscape = maxWidth >= 480.dp
        val isTabletWidth = maxWidth >= 760.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val viewfinderHeight = when {
                        isTabletWidth -> 290.dp
                        isWideLandscape -> 220.dp
                        else -> 260.dp
                    }

                    Column(modifier = Modifier.padding(18.dp)) {
                        SectionTitleRow(
                            title = "Dialysis Machine OCR Scanner",
                            subtitle = "Supports Fresenius 4008S / 5008S, Nipro & B. Braun screens",
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Auto-Capture like QR Code (≥3 metrics)",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Switch(
                                checked = autoCaptureEnabled,
                                onCheckedChange = { autoCaptureEnabled = it },
                                modifier = Modifier.testTag("ocr_autocapture_switch"),
                            )
                        }
                        Spacer(Modifier.height(12.dp))

                        val previewBlock: @Composable (Modifier) -> Unit = { boxMod ->
                            if (cameraActive && hasCameraPermission) {
                                DialysisCameraPreview(
                                    recognizer = recognizer,
                                    useFrontCamera = useFrontCamera,
                                    torchEnabled = torchEnabled,
                                    previewHeight = viewfinderHeight,
                                    onTextRecognized = { rawText ->
                                        val parsed = FreseniusOcrParser.parseDialysisMachineText(rawText)
                                        liveReadout = parsed
                                        if (autoCaptureEnabled && parsed.detectedMetricsCount >= 3 && pendingReviewReadout == null) {
                                            pendingReviewReadout = parsed
                                            cameraActive = false
                                            ChimePlayer.playNotificationChime(context, chimeVolume)
                                        }
                                    },
                                    onToggleCameraLens = {
                                        useFrontCamera = !useFrontCamera
                                        if (useFrontCamera) torchEnabled = false
                                    },
                                    onToggleTorch = { torchEnabled = !torchEnabled },
                                    onManualCapture = {
                                        val current = liveReadout ?: FreseniusOcrParser.parseDialysisMachineText("")
                                        pendingReviewReadout = current
                                        cameraActive = false
                                    },
                                    onStopCamera = { cameraActive = false },
                                    onCameraUnavailable = { msg ->
                                        scanStatusMessage = msg
                                        useFrontCamera = false
                                    },
                                    modifier = boxMod,
                                )
                            } else {
                                Box(
                                    modifier = boxMod
                                        .height(if (isWideLandscape) 144.dp else 180.dp)
                                        .clip(MaterialTheme.shapes.large)
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                        .border(
                                            width = 1.5.dp,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                            shape = MaterialTheme.shapes.large,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(16.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DocumentScanner,
                                            contentDescription = "OCR Machine Viewfinder",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(40.dp),
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = scanStatusMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }
                        }

                        val actionsBlock: @Composable () -> Unit = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Button(
                                        onClick = {
                                            if (hasCameraPermission) {
                                                cameraActive = !cameraActive
                                            } else {
                                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                            }
                                        },
                                        modifier = Modifier.testTag("ocr_toggle_camera_button"),
                                    ) {
                                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (cameraActive) "Pause Camera" else "Start Live OCR",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            useFrontCamera = !useFrontCamera
                                            if (useFrontCamera) torchEnabled = false
                                        },
                                        modifier = Modifier.testTag("ocr_switch_camera_button"),
                                    ) {
                                        Icon(Icons.Default.Cameraswitch, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (useFrontCamera) "Front Cam" else "Back Cam",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        modifier = Modifier.testTag("ocr_pick_photo_button"),
                                    ) {
                                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Scan Photo", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            pendingReviewReadout = ParsedDialysisReadout()
                                        },
                                        modifier = Modifier.testTag("ocr_manual_entry_button"),
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Manual", maxLines = 1)
                                    }
                                    TextButton(
                                        onClick = {
                                            val demo = FreseniusOcrParser.parseDialysisMachineText(
                                                FreseniusOcrParser.sampleFreseniusScreenText
                                            )
                                            liveReadout = demo
                                            pendingReviewReadout = demo
                                        },
                                        modifier = Modifier.testTag("ocr_sample_readout_button"),
                                    ) {
                                        Text("Test Fresenius Sample", maxLines = 1)
                                    }
                                }

                                liveReadout?.takeIf { it.detectedMetricsCount > 0 }?.let { live ->
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        live.bloodFlowQb?.let {
                                            StatusPill("Qb $it mL/min", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                        }
                                        live.dialysateFlowQd?.let {
                                            StatusPill("Qd $it", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                                        }
                                        live.ufGoalMl?.let {
                                            StatusPill("UF Goal $it mL", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                                        }
                                        live.ufRemovedMl?.let {
                                            StatusPill("UF Rem $it mL", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                        }
                                        live.ktv?.let {
                                            StatusPill("Kt/V $it", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                                        }
                                    }
                                }
                            }
                        }

                        if (isWideLandscape) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                previewBlock(Modifier.weight(1.1f))
                                Box(modifier = Modifier.weight(1f)) {
                                    actionsBlock()
                                }
                            }
                        } else {
                            previewBlock(Modifier.fillMaxWidth())
                            Spacer(Modifier.height(12.dp))
                            actionsBlock()
                        }
                    }
                }
            }

        item {
            SectionTitleRow(
                title = "Saved Dialysis Sessions (${sessions.size})",
                subtitle = "Captured from machine screens or entered manually",
            )
        }

        if (sessions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.MonitorHeart,
                    title = "No dialysis sessions logged yet",
                    description = "Point your camera at a Fresenius 4008S/5008S machine screen to auto-capture Qb, Qd, UF Goal, Pressures, and Kt/V.",
                )
            }
        } else {
            items(sessions, key = { it.id }) { session ->
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(session.machineModel, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = dateFmt.format(Date(session.sessionDateMillis)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = { onDeleteSession(session.id) },
                                modifier = Modifier.testTag("delete_session_${session.id}"),
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete dialysis session")
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        val details = buildList {
                            session.bloodFlowQb?.let { add("Qb: $it mL/min") }
                            session.dialysateFlowQd?.let { add("Qd: $it mL/min") }
                            session.ufGoalMl?.let { add("UF Goal: $it mL") }
                            session.ufRemovedMl?.let { add("Removed: $it mL") }
                            session.ufRateMlHr?.let { add("UF Rate: $it mL/h") }
                            session.arterialPressure?.let { add("ART: $it") }
                            session.venousPressure?.let { add("VEN: $it") }
                            session.tmpPressure?.let { add("TMP: $it") }
                            session.conductivityMsCm?.let { add("Cond: $it") }
                            session.temperatureC?.let { add("Temp: $it°C") }
                            session.ktv?.let { add("Kt/V: $it") }
                            if (session.systolicBp != null && session.diastolicBp != null) {
                                add("BP: ${session.systolicBp}/${session.diastolicBp}")
                            }
                            session.preWeightKg?.let { add("Pre: $it kg") }
                            session.postWeightKg?.let { add("Post: $it kg") }
                        }
                        Text(
                            text = details.joinToString("  •  ").ifBlank { "Dialysis record" },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (session.notes.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = session.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
    }

    pendingReviewReadout?.let { captured ->
        ConfirmDialysisCaptureDialog(
            parsed = captured,
            onDismiss = { pendingReviewReadout = null },
            onSave = { entity ->
                onSaveSession(entity)
                pendingReviewReadout = null
            },
        )
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun DialysisCameraPreview(
    recognizer: com.google.mlkit.vision.text.TextRecognizer,
    useFrontCamera: Boolean,
    torchEnabled: Boolean,
    previewHeight: androidx.compose.ui.unit.Dp,
    onTextRecognized: (String) -> Unit,
    onToggleCameraLens: () -> Unit,
    onToggleTorch: () -> Unit,
    onManualCapture: () -> Unit,
    onStopCamera: () -> Unit,
    onCameraUnavailable: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var lastAnalyzedMs by remember { mutableStateOf(0L) }

    val hasFlash = boundCamera?.cameraInfo?.hasFlashUnit() == true

    LaunchedEffect(useFrontCamera, previewViewRef, lifecycleOwner) {
        val previewView = previewViewRef ?: return@LaunchedEffect
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            cameraProviderRef = cameraProvider
            val preferredSelector = if (useFrontCamera) {
                CameraSelector.DEFAULT_FRONT_CAMERA
            } else {
                CameraSelector.DEFAULT_BACK_CAMERA
            }
            val selectorToBind = when {
                cameraProvider.hasCamera(preferredSelector) -> preferredSelector
                cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> {
                    if (useFrontCamera) onCameraUnavailable("Front camera not available on this device; using back camera.")
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                else -> {
                    onCameraUnavailable("No camera hardware available on this device.")
                    return@addListener
                }
            }

            val preview = Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
            }
            val imageAnalysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
                val now = System.currentTimeMillis()
                val mediaImage = imageProxy.image
                if (mediaImage != null && now - lastAnalyzedMs > 450L) {
                    lastAnalyzedMs = now
                    val inputImage = InputImage.fromMediaImage(
                        mediaImage,
                        imageProxy.imageInfo.rotationDegrees,
                    )
                    recognizer.process(inputImage)
                        .addOnSuccessListener { result ->
                            if (result.text.isNotBlank()) {
                                onTextRecognized(result.text)
                            }
                        }
                        .addOnCompleteListener {
                            imageProxy.close()
                        }
                } else {
                    imageProxy.close()
                }
            }

            try {
                cameraProvider.unbindAll()
                boundCamera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    selectorToBind,
                    preview,
                    imageAnalysis,
                )
            } catch (_: Exception) {
                onCameraUnavailable("Unable to start selected camera.")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    DisposableEffect(torchEnabled, boundCamera, hasFlash) {
        if (hasFlash) {
            boundCamera?.cameraControl?.enableTorch(torchEnabled)
        }
        onDispose { }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { cameraProviderRef?.unbindAll() }
            analysisExecutor.shutdown()
        }
    }

    Box(
        modifier = modifier
            .height(previewHeight)
            .clip(MaterialTheme.shapes.large)
            .border(2.dp, BrandEmeraldGlow, MaterialTheme.shapes.large),
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PreviewView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                }
            },
            update = { view ->
                if (previewViewRef !== view) {
                    previewViewRef = view
                }
            },
        )

        // Top-right lens & torch quick controls so bottom bar never crowds in landscape
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.50f)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (hasFlash) {
                IconButton(onClick = onToggleTorch) {
                    Icon(
                        imageVector = if (torchEnabled) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                        contentDescription = "Toggle flashlight",
                        tint = Color.White,
                    )
                }
            }
            IconButton(
                onClick = onToggleCameraLens,
                modifier = Modifier.testTag("ocr_preview_flip_camera_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.Cameraswitch,
                    contentDescription = if (useFrontCamera) "Switch to back camera" else "Switch to front camera",
                    tint = Color.White,
                )
            }
        }

        // Targeting frame overlay positioned cleanly above bottom control bar
        val reticleHeight = (previewHeight - 86.dp).coerceIn(82.dp, 146.dp)
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 44.dp, top = 8.dp)
                .fillMaxWidth(0.82f)
                .height(reticleHeight)
                .border(2.dp, BrandCyanGlow.copy(alpha = 0.85f), RoundedCornerShape(14.dp)),
        )

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.58f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = onManualCapture,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier.testTag("ocr_capture_now_button"),
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Capture", maxLines = 1)
            }
            TextButton(onClick = onStopCamera) {
                Text("Close", color = Color.White, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ConfirmDialysisCaptureDialog(
    parsed: ParsedDialysisReadout,
    onDismiss: () -> Unit,
    onSave: (DialysisSessionEntity) -> Unit,
) {
    var model by remember { mutableStateOf(parsed.machineModel) }
    var qb by remember { mutableStateOf(parsed.bloodFlowQb?.toString() ?: "") }
    var qd by remember { mutableStateOf(parsed.dialysateFlowQd?.toString() ?: "") }
    var ufGoal by remember { mutableStateOf(parsed.ufGoalMl?.toString() ?: "") }
    var ufRem by remember { mutableStateOf(parsed.ufRemovedMl?.toString() ?: "") }
    var ufRate by remember { mutableStateOf(parsed.ufRateMlHr?.toString() ?: "") }
    var art by remember { mutableStateOf(parsed.arterialPressure?.toString() ?: "") }
    var ven by remember { mutableStateOf(parsed.venousPressure?.toString() ?: "") }
    var ktv by remember { mutableStateOf(parsed.ktv?.toString() ?: "") }
    var sys by remember { mutableStateOf(parsed.systolicBp?.toString() ?: "") }
    var dia by remember { mutableStateOf(parsed.diastolicBp?.toString() ?: "") }
    var preWt by remember { mutableStateOf("") }
    var postWt by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Verify Dialysis Machine Data") },
        text = {
            Column(
                modifier = Modifier
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Machine Model") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("ocr_confirm_model_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField(qb, { qb = it }, "Qb (mL/min)", Modifier.weight(1f))
                    NumField(qd, { qd = it }, "Qd (mL/min)", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField(ufGoal, { ufGoal = it }, "UF Goal (mL)", Modifier.weight(1f))
                    NumField(ufRem, { ufRem = it }, "UF Rem (mL)", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField(ufRate, { ufRate = it }, "UF Rate", Modifier.weight(1f))
                    NumField(ktv, { ktv = it }, "Kt/V", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField(art, { art = it }, "ART mmHg", Modifier.weight(1f))
                    NumField(ven, { ven = it }, "VEN mmHg", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField(sys, { sys = it }, "BP Sys", Modifier.weight(1f))
                    NumField(dia, { dia = it }, "BP Dia", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField(preWt, { preWt = it }, "Pre Wt (kg)", Modifier.weight(1f))
                    NumField(postWt, { postWt = it }, "Post Wt (kg)", Modifier.weight(1f))
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Session Notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        DialysisSessionEntity(
                            sessionDateMillis = System.currentTimeMillis(),
                            machineModel = model.trim().ifBlank { "Fresenius Hemodialysis" },
                            bloodFlowQb = qb.toIntOrNull(),
                            dialysateFlowQd = qd.toIntOrNull(),
                            ufGoalMl = ufGoal.toIntOrNull(),
                            ufRemovedMl = ufRem.toIntOrNull(),
                            ufRateMlHr = ufRate.toIntOrNull(),
                            arterialPressure = art.toIntOrNull(),
                            venousPressure = ven.toIntOrNull(),
                            tmpPressure = parsed.tmpPressure,
                            conductivityMsCm = parsed.conductivityMsCm,
                            temperatureC = parsed.temperatureC,
                            ktv = ktv.toDoubleOrNull(),
                            durationMinutes = parsed.durationMinutes,
                            preWeightKg = preWt.toDoubleOrNull(),
                            postWeightKg = postWt.toDoubleOrNull(),
                            systolicBp = sys.toIntOrNull(),
                            diastolicBp = dia.toIntOrNull(),
                            rawOcrText = parsed.rawText,
                            notes = notes.trim(),
                        )
                    )
                },
                modifier = Modifier.testTag("ocr_save_session_button"),
            ) { Text("Save Session") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Discard") }
        },
    )
}

@Composable
private fun NumField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.filter { ch -> ch.isDigit() || ch == '.' || ch == '-' }) },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = modifier,
    )
}
