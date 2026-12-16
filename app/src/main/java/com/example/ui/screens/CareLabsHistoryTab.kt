package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MedicalInformation
import androidx.compose.material.icons.filled.PictureAsPdf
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.LabResultEntity
import com.example.data.local.MedicalHistoryEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionTitleRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrandCyanGlow
import com.example.ui.theme.PositiveEmerald
import com.example.ui.theme.PositiveEmeraldContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CareLabsHistoryTab(
    labs: List<LabResultEntity>,
    history: MedicalHistoryEntity?,
    onAddLabResult: (LabResultEntity) -> Unit,
    onDeleteLabResult: (Long) -> Unit,
    onSaveMedicalHistory: (MedicalHistoryEntity) -> Unit,
    onExportPdf: () -> Unit,
) {
    var showAddLab by remember { mutableStateOf(false) }
    var showEditHistory by remember { mutableStateOf(false) }
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    val crTrend = remember(labs) {
        labs.mapNotNull { it.creatinineMgDl }.reversed().takeLast(8)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val horizontalPad = ((maxWidth - 880.dp) / 2f).coerceAtLeast(16.dp)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
        // 1. Medical History Summary Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    @OptIn(ExperimentalLayoutApi::class)
                    SectionTitleRow(
                        title = "Medical History",
                        subtitle = "Saved offline for clinic visits & PDF reports",
                        trailing = {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onExportPdf,
                                    modifier = Modifier.testTag("labs_export_pdf_button"),
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("PDF", maxLines = 1)
                                }
                                FilledTonalButton(
                                    onClick = { showEditHistory = true },
                                    modifier = Modifier.testTag("edit_medical_history_button"),
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Edit", maxLines = 1)
                                }
                            }
                        },
                    )
                    Spacer(Modifier.height(12.dp))
                    if (history == null || history.patientName.isBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.MedicalInformation,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Tap Edit to save your CKD stage, dry weight, AV fistula/access site, nephrologist, dialysis center, and allergies.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        Text(
                            text = "${history.patientName} • ${history.bloodGroup.ifBlank { "Blood Group -" }} • ${history.age.ifBlank { "-" }} yrs",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${history.ckdStage} • ${history.dialysisType}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Dry Weight: ${history.dryWeightKg?.let { "$it kg" } ?: "-"} • Access: ${history.accessType} (${history.accessSite.ifBlank { "-" }})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (history.nephrologistName.isNotBlank() || history.dialysisCenter.isNotBlank()) {
                            Text(
                                text = "Dr. ${history.nephrologistName.ifBlank { "-" }} • ${history.dialysisCenter.ifBlank { "-" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (history.allergies.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Allergies: ${history.allergies}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }

        // 2. Creatinine Sparkline (when >= 2 labs)
        if (crTrend.size >= 2) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Creatinine Trend (mg/dL)", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(10.dp))
                        val lineColor = BrandCyanGlow
                        val dotColor = MaterialTheme.colorScheme.primary
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(96.dp)
                        ) {
                            val minV = (crTrend.minOrNull() ?: 0.0).toFloat()
                            val maxV = (crTrend.maxOrNull() ?: 1.0).toFloat()
                            val range = (maxV - minV).coerceAtLeast(0.5f)
                            val path = Path()
                            val pts = crTrend.mapIndexed { idx, v ->
                                val x = (idx.toFloat() / (crTrend.size - 1).coerceAtLeast(1)) * (size.width - 24f) + 12f
                                val norm = ((v.toFloat() - minV) / range)
                                val y = size.height - 14f - norm * (size.height - 28f)
                                Offset(x, y)
                            }
                            pts.forEachIndexed { idx, offset ->
                                if (idx == 0) path.moveTo(offset.x, offset.y) else path.lineTo(offset.x, offset.y)
                            }
                            drawPath(
                                path = path,
                                color = lineColor,
                                style = Stroke(width = 5f, cap = StrokeCap.Round),
                            )
                            pts.forEach { pt ->
                                drawCircle(color = dotColor, radius = 8f, center = pt)
                            }
                        }
                    }
                }
            }
        }

        // 3. Lab Results Header
        item {
            SectionTitleRow(
                title = "Lab Results (${labs.size})",
                subtitle = "Creatinine, Potassium, Hb, Urea, eGFR & BP",
                trailing = {
                    Button(
                        onClick = { showAddLab = true },
                        modifier = Modifier.testTag("add_lab_result_button"),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Lab")
                    }
                },
            )
        }

        if (labs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Biotech,
                    title = "No lab results saved yet",
                    description = "Log your routine renal panel (Creatinine, Potassium, Hemoglobin, Urea, Calcium, Phosphorus) to track trends and include in PDF reports.",
                    action = {
                        Button(
                            onClick = { showAddLab = true },
                            modifier = Modifier.testTag("empty_add_lab_button"),
                        ) { Text("Record Lab Panel") }
                    },
                )
            }
        } else {
            items(labs, key = { it.id }) { lab ->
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
                                Text(
                                    text = dateFmt.format(Date(lab.testDateMillis)),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                if (lab.labCenter.isNotBlank()) {
                                    Text(
                                        text = lab.labCenter,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                lab.potassiumMeqL?.let { k ->
                                    val highK = k > 5.5 || k < 3.5
                                    StatusPill(
                                        text = "K+ $k",
                                        containerColor = if (highK) WarningAmberContainer else PositiveEmeraldContainer,
                                        contentColor = if (highK) WarningAmber else PositiveEmerald,
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteLabResult(lab.id) },
                                    modifier = Modifier.testTag("delete_lab_${lab.id}"),
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete lab result")
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        val metrics = buildList {
                            lab.creatinineMgDl?.let { add("Cr: $it mg/dL") }
                            lab.egfr?.let { add("eGFR: $it") }
                            lab.hemoglobinGDl?.let { add("Hb: $it g/dL") }
                            lab.ureaMgDl?.let { add("Urea: $it mg/dL") }
                            lab.sodiumMeqL?.let { add("Na+: $it") }
                            lab.calciumMgDl?.let { add("Ca: $it") }
                            lab.phosphorusMgDl?.let { add("PO4: $it") }
                            lab.albuminGDl?.let { add("Alb: $it") }
                            if (lab.systolicBp != null && lab.diastolicBp != null) {
                                add("BP: ${lab.systolicBp}/${lab.diastolicBp}")
                            }
                            lab.weightKg?.let { add("Wt: $it kg") }
                        }
                        Text(
                            text = metrics.joinToString("  •  ").ifBlank { "Recorded panel" },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (lab.notes.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = lab.notes,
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

    if (showAddLab) {
        AddLabResultDialog(
            onDismiss = { showAddLab = false },
            onSave = {
                onAddLabResult(it)
                showAddLab = false
            },
        )
    }

    if (showEditHistory) {
        EditMedicalHistoryDialog(
            initial = history ?: MedicalHistoryEntity(),
            onDismiss = { showEditHistory = false },
            onSave = {
                onSaveMedicalHistory(it)
                showEditHistory = false
            },
        )
    }
}

@Composable
private fun AddLabResultDialog(
    onDismiss: () -> Unit,
    onSave: (LabResultEntity) -> Unit,
) {
    var cr by remember { mutableStateOf("") }
    var egfr by remember { mutableStateOf("") }
    var k by remember { mutableStateOf("") }
    var na by remember { mutableStateOf("") }
    var hb by remember { mutableStateOf("") }
    var urea by remember { mutableStateOf("") }
    var ca by remember { mutableStateOf("") }
    var phos by remember { mutableStateOf("") }
    var sys by remember { mutableStateOf("") }
    var dia by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    var labCenter by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Lab Panel") },
        text = {
            Column(
                modifier = Modifier
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = labCenter,
                    onValueChange = { labCenter = it },
                    label = { Text("Lab / Hospital Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DecimalField(cr, { cr = it }, "Creatinine", Modifier.weight(1f).testTag("lab_cr_input"))
                    DecimalField(k, { k = it }, "K+ (mEq/L)", Modifier.weight(1f).testTag("lab_k_input"))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DecimalField(hb, { hb = it }, "Hemoglobin", Modifier.weight(1f))
                    DecimalField(urea, { urea = it }, "Urea / BUN", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DecimalField(egfr, { egfr = it }, "eGFR", Modifier.weight(1f))
                    DecimalField(na, { na = it }, "Sodium Na+", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DecimalField(ca, { ca = it }, "Calcium", Modifier.weight(1f))
                    DecimalField(phos, { phos = it }, "Phosphorus", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DecimalField(sys, { sys = it }, "BP Sys", Modifier.weight(1f))
                    DecimalField(dia, { dia = it }, "BP Dia", Modifier.weight(1f))
                }
                DecimalField(weight, { weight = it }, "Weight (kg)", Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Doctor Notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        LabResultEntity(
                            testDateMillis = System.currentTimeMillis(),
                            creatinineMgDl = cr.toDoubleOrNull(),
                            egfr = egfr.toDoubleOrNull(),
                            potassiumMeqL = k.toDoubleOrNull(),
                            sodiumMeqL = na.toDoubleOrNull(),
                            hemoglobinGDl = hb.toDoubleOrNull(),
                            ureaMgDl = urea.toDoubleOrNull(),
                            calciumMgDl = ca.toDoubleOrNull(),
                            phosphorusMgDl = phos.toDoubleOrNull(),
                            systolicBp = sys.toIntOrNull(),
                            diastolicBp = dia.toIntOrNull(),
                            weightKg = weight.toDoubleOrNull(),
                            labCenter = labCenter.trim(),
                            notes = notes.trim(),
                        )
                    )
                },
                modifier = Modifier.testTag("save_lab_confirm_button"),
            ) { Text("Save Lab") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun EditMedicalHistoryDialog(
    initial: MedicalHistoryEntity,
    onDismiss: () -> Unit,
    onSave: (MedicalHistoryEntity) -> Unit,
) {
    var name by remember { mutableStateOf(initial.patientName) }
    var age by remember { mutableStateOf(initial.age) }
    var bloodGroup by remember { mutableStateOf(initial.bloodGroup) }
    var ckdStage by remember { mutableStateOf(initial.ckdStage) }
    var dialysisType by remember { mutableStateOf(initial.dialysisType) }
    var dryWeight by remember { mutableStateOf(initial.dryWeightKg?.toString() ?: "") }
    var accessType by remember { mutableStateOf(initial.accessType) }
    var accessSite by remember { mutableStateOf(initial.accessSite) }
    var nephrologist by remember { mutableStateOf(initial.nephrologistName) }
    var center by remember { mutableStateOf(initial.dialysisCenter) }
    var allergies by remember { mutableStateOf(initial.allergies) }
    var comorbidities by remember { mutableStateOf(initial.comorbidities) }
    var emergency by remember { mutableStateOf(initial.emergencyContact) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Medical History Profile") },
        text = {
            Column(
                modifier = Modifier
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Patient Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("history_name_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = age, onValueChange = { age = it }, label = { Text("Age") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = bloodGroup, onValueChange = { bloodGroup = it }, label = { Text("Blood Group") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = ckdStage, onValueChange = { ckdStage = it }, label = { Text("CKD Stage") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = dialysisType, onValueChange = { dialysisType = it }, label = { Text("Dialysis Modality") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DecimalField(dryWeight, { dryWeight = it }, "Dry Wt (kg)", Modifier.weight(1f))
                    OutlinedTextField(value = accessType, onValueChange = { accessType = it }, label = { Text("Access Type") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = accessSite, onValueChange = { accessSite = it }, label = { Text("Access Site (e.g. Left Forearm)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nephrologist, onValueChange = { nephrologist = it }, label = { Text("Nephrologist Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = center, onValueChange = { center = it }, label = { Text("Hospital / Dialysis Center") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = allergies, onValueChange = { allergies = it }, label = { Text("Allergies") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = comorbidities, onValueChange = { comorbidities = it }, label = { Text("Other Conditions (e.g. HTN, Diabetes)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = emergency, onValueChange = { emergency = it }, label = { Text("Emergency Contact") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            patientName = name.trim(),
                            age = age.trim(),
                            bloodGroup = bloodGroup.trim(),
                            ckdStage = ckdStage.trim(),
                            dialysisType = dialysisType.trim(),
                            dryWeightKg = dryWeight.toDoubleOrNull(),
                            accessType = accessType.trim(),
                            accessSite = accessSite.trim(),
                            nephrologistName = nephrologist.trim(),
                            dialysisCenter = center.trim(),
                            allergies = allergies.trim(),
                            comorbidities = comorbidities.trim(),
                            emergencyContact = emergency.trim(),
                        )
                    )
                },
                modifier = Modifier.testTag("save_history_confirm_button"),
            ) { Text("Save Profile") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun DecimalField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.filter { ch -> ch.isDigit() || ch == '.' }) },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = modifier,
    )
}
