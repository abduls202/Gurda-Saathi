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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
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
    var cameraActive by remember { mutableStateOf(false) }
    var autoCaptureEnabled by remember { mutableStateOf(true) }
    var torchEnabled by remember { mutableStateOf(false) }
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

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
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

                    if (cameraActive && hasCameraPermission) {
                        DialysisCameraPreview(
                            recognizer = recognizer,
                            torchEnabled = torchEnabled,
                            onTextRecognized = { rawText ->
                                val parsed = FreseniusOcrParser.parseDialysisMachineText(rawText)
                                liveReadout = parsed
                                if (autoCaptureEnabled && parsed.detectedMetricsCount >= 3 && pendingReviewReadout == null) {
                                    pendingReviewReadout = parsed
                                    cameraActive = false
                                    ChimePlayer.playNotificationChime(context, chimeVolume)
                                }
                            },
                            onToggleTorch = { torchEnabled = !torchEnabled },
                            onManualCapture = {
                                val current = liveReadout ?: FreseniusOcrParser.parseDialysisMachineText("")
                                pendingReviewReadout = current
                                cameraActive = false
                            },
                            onStopCamera = { cameraActive = false },
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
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
                                    modifier = Modifier.size(44.dp),
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = scanStatusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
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
                            Text(if (cameraActive) "Pause Camera" else "Start Live OCR")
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
                            Text("Scan Photo")
                        }
                        OutlinedButton(
                            onClick = {
                                pendingReviewReadout = ParsedDialysisReadout()
                            },
                            modifier = Modifier.testTag("ocr_manual_entry_button"),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Manual")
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
                            Text("Test Fresenius Sample")
                        }
                    }

                    liveReadout?.takeIf { it.detectedMetricsCount > 0 }?.let { live ->
                        Spacer(Modifier.height(12.dp))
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
    torchEnabled: Boolean,
    onTextRecognized: (String) -> Unit,
    onToggleTorch: () -> Unit,
    onManualCapture: () -> Unit,
    onStopCamera: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var lastAnalyzedMs by remember { mutableStateOf(0L) }

    DisposableEffect(torchEnabled, boundCamera) {
        boundCamera?.cameraControl?.enableTorch(torchEnabled)
        onDispose { }
    }

    DisposableEffect(Unit) {
        onDispose { analysisExecutor.shutdown() }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(270.dp)
            .clip(MaterialTheme.shapes.large)
            .border(2.dp, BrandEmeraldGlow, MaterialTheme.shapes.large),
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                }
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()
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
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            imageAnalysis,
                        )
                    } catch (_: Exception) {
                    }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            },
        )

        // Targeting frame overlay
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.84f)
                .height(150.dp)
                .border(2.dp, BrandCyanGlow.copy(alpha = 0.85f), RoundedCornerShape(14.dp)),
        )

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onToggleTorch) {
                Icon(
                    imageVector = if (torchEnabled) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                    contentDescription = "Toggle flashlight",
                    tint = Color.White,
                )
            }
            Button(
                onClick = onManualCapture,
                modifier = Modifier.testTag("ocr_capture_now_button"),
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Capture Frame")
            }
            TextButton(onClick = onStopCamera) {
                Text("Close", color = Color.White)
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
                modifier = Modifier.verticalScroll(rememberScrollState()),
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
