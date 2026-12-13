package com.example.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.MedicineCategory
import com.example.data.preferences.AppSettings
import com.example.data.repository.FullReportSnapshot
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportGenerator {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f

    fun generateClinicalReportPdf(
        context: Context,
        snapshot: FullReportSnapshot,
        settings: AppSettings,
    ): Uri {
        val doc = PdfDocument()
        val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        val shortDate = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

        val headerBgPaint = Paint().apply { color = Color.rgb(7, 68, 96) }
        val accentPaint = Paint().apply { color = Color.rgb(13, 138, 106) }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 20f
            isFakeBoldText = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.rgb(194, 245, 228)
            textSize = 11f
        }
        val sectionPaint = Paint().apply {
            color = Color.rgb(11, 111, 164)
            textSize = 14f
            isFakeBoldText = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(25, 40, 38)
            textSize = 10.5f
        }
        val mutedPaint = Paint().apply {
            color = Color.rgb(90, 110, 106)
            textSize = 9.5f
        }
        val linePaint = Paint().apply {
            color = Color.rgb(200, 224, 218)
            strokeWidth = 1f
        }

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = 0f

        fun drawHeader(c: Canvas, isContinuation: Boolean) {
            c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), if (isContinuation) 54f else 84f, headerBgPaint)
            c.drawRect(0f, if (isContinuation) 50f else 80f, PAGE_WIDTH.toFloat(), if (isContinuation) 54f else 84f, accentPaint)
            c.drawText("Gurda Saathi — Clinical Kidney & Dialysis Report", MARGIN, 32f, titlePaint)
            if (!isContinuation) {
                c.drawText("Generated on ${dateFormat.format(Date())}", MARGIN, 54f, subtitlePaint)
            }
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - 44f) {
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                drawHeader(canvas, true)
                y = 76f
            }
        }

        fun drawSectionTitle(title: String) {
            ensureSpace(34f)
            y += 10f
            canvas.drawText(title, MARGIN, y, sectionPaint)
            y += 6f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
            y += 16f
        }

        fun drawLineItem(line: String, secondary: String? = null) {
            ensureSpace(if (secondary != null) 30f else 18f)
            canvas.drawText(line.take(92), MARGIN, y, bodyPaint)
            y += 14f
            if (!secondary.isNullOrBlank()) {
                canvas.drawText(secondary.take(100), MARGIN + 10f, y, mutedPaint)
                y += 14f
            }
        }

        drawHeader(canvas, false)
        y = 106f

        // 1. Medical History
        drawSectionTitle("1. Patient Medical History & Profile")
        val h = snapshot.history
        if (h == null || (h.patientName.isBlank() && h.nephrologistName.isBlank() && h.dialysisCenter.isBlank())) {
            drawLineItem("No medical history profile saved yet. Configure in Care Log -> Labs & History.")
        } else {
            drawLineItem(
                "Patient: ${h.patientName.ifBlank { "Not specified" }}  |  Age: ${h.age.ifBlank { "-" }}  |  Blood Group: ${h.bloodGroup.ifBlank { "-" }}"
            )
            drawLineItem(
                "Stage: ${h.ckdStage}  |  Modality: ${h.dialysisType}  |  Dry Weight: ${h.dryWeightKg?.let { "$it kg" } ?: "-"}"
            )
            drawLineItem(
                "Access: ${h.accessType} (${h.accessSite.ifBlank { "-" }})  |  Daily Fluid Limit: ${settings.dailyFluidLimitMl} mL"
            )
            drawLineItem(
                "Nephrologist: ${h.nephrologistName.ifBlank { "-" }}  |  Center: ${h.dialysisCenter.ifBlank { "-" }}"
            )
            if (h.allergies.isNotBlank() || h.comorbidities.isNotBlank()) {
                drawLineItem("Allergies: ${h.allergies.ifBlank { "None recorded" }}  |  Conditions: ${h.comorbidities.ifBlank { "-" }}")
            }
        }

        // 2. Dialysis Machine Sessions
        drawSectionTitle("2. Dialysis Machine Sessions (Recent ${minOf(10, snapshot.dialysisSessions.size)})")
        if (snapshot.dialysisSessions.isEmpty()) {
            drawLineItem("No dialysis sessions logged yet.")
        } else {
            snapshot.dialysisSessions.take(10).forEach { s ->
                val primary = "${shortDate.format(Date(s.sessionDateMillis))} • ${s.machineModel} • Qb:${s.bloodFlowQb ?: "-"} Qd:${s.dialysateFlowQd ?: "-"}"
                val secondary = "UF Goal:${s.ufGoalMl ?: "-"}mL | UF Rem:${s.ufRemovedMl ?: "-"}mL | ART:${s.arterialPressure ?: "-"} VEN:${s.venousPressure ?: "-"} | Kt/V:${s.ktv ?: "-"} | BP:${s.systolicBp ?: "-"}/${s.diastolicBp ?: "-"}"
                drawLineItem(primary, secondary)
            }
        }

        // 3. Lab Results
        drawSectionTitle("3. Laboratory Results (Recent ${minOf(10, snapshot.labs.size)})")
        if (snapshot.labs.isEmpty()) {
            drawLineItem("No laboratory results logged yet.")
        } else {
            snapshot.labs.take(10).forEach { l ->
                val primary = "${shortDate.format(Date(l.testDateMillis))} (${l.labCenter.ifBlank { "Lab" }}) • Cr: ${l.creatinineMgDl ?: "-"} mg/dL | K+: ${l.potassiumMeqL ?: "-"} | Hb: ${l.hemoglobinGDl ?: "-"}"
                val secondary = "eGFR: ${l.egfr ?: "-"} | Urea: ${l.ureaMgDl ?: "-"} | Na+: ${l.sodiumMeqL ?: "-"} | Ca: ${l.calciumMgDl ?: "-"} | PO4: ${l.phosphorusMgDl ?: "-"} | BP: ${l.systolicBp ?: "-"}/${l.diastolicBp ?: "-"}"
                drawLineItem(primary, secondary)
            }
        }

        // 4. Prescribed Medicines
        drawSectionTitle("4. Prescribed Medicines (${snapshot.medicines.size})")
        if (snapshot.medicines.isEmpty()) {
            drawLineItem("No medicines recorded yet.")
        } else {
            snapshot.medicines.forEach { m ->
                val catLabel = MedicineCategory.entries.firstOrNull { it.name == m.category }?.label ?: m.category
                val timeStr = String.format(Locale.US, "%02d:%02d", m.reminderHour, m.reminderMinute)
                drawLineItem(
                    "${m.name} [$catLabel] — ${m.dosage} at $timeStr",
                    "Doctor: ${m.doctorName.ifBlank { "-" }} | Instructions: ${m.instructions.ifBlank { "-" }}"
                )
            }
        }

        // 5. Fluid Intake & Expenses Summary
        drawSectionTitle("5. Fluid Intake & Expense Overview")
        val weekAgo = System.currentTimeMillis() - 7L * 24 * 3600 * 1000
        val recentFluids = snapshot.fluids.filter { it.timestampMillis >= weekAgo }
        val totalWeekFluid = recentFluids.sumOf { it.amountMl }
        drawLineItem("7-Day Logged Fluid Total: $totalWeekFluid mL across ${recentFluids.size} entries (Daily Limit: ${settings.dailyFluidLimitMl} mL)")

        val totalExpenses = snapshot.expenses.sumOf { it.amount }
        drawLineItem("Total Recorded Medical & Dialysis Expenses: ${settings.currencyCode} ${String.format(Locale.US, "%.0f", totalExpenses)} (${snapshot.expenses.size} entries)")

        doc.finishPage(page)

        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val fileName = "GurdaSaathi_Report_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())}.pdf"
        val outFile = File(dir, fileName)
        FileOutputStream(outFile).use { fos ->
            doc.writeTo(fos)
        }
        doc.close()

        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
    }
}
