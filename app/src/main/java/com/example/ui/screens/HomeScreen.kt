package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DialysisSessionEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.FluidEntryEntity
import com.example.data.local.LabResultEntity
import com.example.data.local.MedicalHistoryEntity
import com.example.data.local.MedicineCategory
import com.example.data.local.MedicineEntity
import com.example.data.preferences.AppSettings
import com.example.data.repository.GurdaRepository
import com.example.data.spiritual.ComfortContent
import com.example.ui.components.FluidProgressRing
import com.example.ui.components.GurdaGradientBanner
import com.example.ui.components.SectionTitleRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.PositiveEmerald
import com.example.ui.theme.PositiveEmeraldContainer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    settings: AppSettings,
    todayFluids: List<FluidEntryEntity>,
    medicines: List<MedicineEntity>,
    labs: List<LabResultEntity>,
    sessions: List<DialysisSessionEntity>,
    history: MedicalHistoryEntity?,
    expenses: List<ExpenseEntity>,
    onQuickAddFluid: (Int, String) -> Unit,
    onMarkMedicineTaken: (Long) -> Unit,
    onOpenFluids: () -> Unit,
    onOpenMedicines: () -> Unit,
    onOpenLabs: () -> Unit,
    onOpenScanner: () -> Unit,
    onOpenComfort: () -> Unit,
    onOpenBudget: () -> Unit,
    onExportPdf: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val consumedMl = remember(todayFluids) { todayFluids.sumOf { it.amountMl } }
    val remainingMl = (settings.dailyFluidLimitMl - consumedMl).coerceAtLeast(0)
    val todayKey = remember { GurdaRepository.todayKey() }
    val pendingMedicines = remember(medicines, todayKey) {
        medicines.filter { it.lastTakenDayKey != todayKey }
    }
    val nextMedicine = pendingMedicines.firstOrNull()
    val latestSession = sessions.firstOrNull()
    val latestLab = labs.firstOrNull()

    val currentMonthExpenses = remember(expenses) {
        val cal = Calendar.getInstance()
        val targetMonth = cal.get(Calendar.MONTH)
        val targetYear = cal.get(Calendar.YEAR)
        expenses.filter {
            val c = Calendar.getInstance().apply { timeInMillis = it.dateMillis }
            c.get(Calendar.MONTH) == targetMonth && c.get(Calendar.YEAR) == targetYear
        }.sumOf { it.amount }
    }

    val dailyVerse = remember {
        val dayIndex = Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % ComfortContent.quranicVerses.size
        ComfortContent.quranicVerses[dayIndex]
    }

    val patientDisplay = history?.patientName?.takeIf { it.isNotBlank() } ?: "Saathi"

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val horizontalPad = ((maxWidth - 960.dp) / 2f).coerceAtLeast(16.dp)
        val isTabletTwoCol = maxWidth >= 740.dp
        val wideToolRow = maxWidth >= 520.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
        // 1. Hero Welcome + Daily Fluid Allowance Card
        item {
            GurdaGradientBanner {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Assalamu Alaikum, $patientDisplay",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = history?.dialysisType?.takeIf { it.isNotBlank() }
                                ?: "Your daily kidney & dialysis companion",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFD0ECFF),
                        )
                    }
                    Image(
                        painter = painterResource(id = R.drawable.img_gurda_saathi_logo_1797157922195),
                        contentDescription = "Gurda Saathi Emblem",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp)),
                    )
                }
                Spacer(Modifier.height(16.dp))
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Today's Fluid Allowance",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFC2F5E4),
                            )
                            Text(
                                text = "$consumedMl / ${settings.dailyFluidLimitMl} mL",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                            Text(
                                text = if (consumedMl <= settings.dailyFluidLimitMl) {
                                    "$remainingMl mL remaining safely today"
                                } else {
                                    "${consumedMl - settings.dailyFluidLimitMl} mL above daily limit"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFE0F2EF),
                            )
                        }
                        FilledTonalButton(
                            onClick = onOpenFluids,
                            modifier = Modifier.testTag("home_open_fluids_button"),
                        ) {
                            Icon(Icons.Default.WaterDrop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Log")
                        }
                    }
                }
            }
        }

        // 2 & 3. Fluid Ring + Medicine Schedule (2-column on tablets, stacked on phones)
        val fluidLogCard: @Composable () -> Unit = {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    SectionTitleRow(
                        title = "Quick Fluid Log",
                        subtitle = "Tap a cup size to record immediately",
                        trailing = {
                            FilledTonalButton(
                                onClick = onOpenFluids,
                                modifier = Modifier.testTag("home_fluid_history_button"),
                            ) { Text("Details", maxLines = 1) }
                        },
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        FluidProgressRing(
                            consumedMl = consumedMl,
                            limitMl = settings.dailyFluidLimitMl,
                            size = 114.dp,
                            strokeWidth = 11.dp,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                QuickSipButton(
                                    label = "+50 mL",
                                    sub = "Sip",
                                    onClick = { onQuickAddFluid(50, "Water") },
                                    modifier = Modifier.weight(1f).testTag("quick_sip_50"),
                                )
                                QuickSipButton(
                                    label = "+150 mL",
                                    sub = "Cup",
                                    onClick = { onQuickAddFluid(150, "Tea / Cup") },
                                    modifier = Modifier.weight(1f).testTag("quick_sip_150"),
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                QuickSipButton(
                                    label = "+250 mL",
                                    sub = "Glass",
                                    onClick = { onQuickAddFluid(250, "Water") },
                                    modifier = Modifier.weight(1f).testTag("quick_sip_250"),
                                )
                                QuickSipButton(
                                    label = "+500 mL",
                                    sub = "Bottle",
                                    onClick = { onQuickAddFluid(500, "Bottle") },
                                    modifier = Modifier.weight(1f).testTag("quick_sip_500"),
                                )
                            }
                        }
                    }
                }
            }
        }

        val medicineScheduleCard: @Composable () -> Unit = {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    SectionTitleRow(
                        title = "Medicine Schedule",
                        subtitle = "${medicines.size - pendingMedicines.size} of ${medicines.size} doses taken today",
                        trailing = {
                            FilledTonalButton(
                                onClick = onOpenMedicines,
                                modifier = Modifier.testTag("home_open_medicines_button"),
                            ) { Text("All", maxLines = 1) }
                        },
                    )
                    Spacer(Modifier.height(12.dp))
                    if (medicines.isEmpty()) {
                        Text(
                            text = "Add medicines prescribed by your nephrologist (Pills, Syrups, Injections) to receive heavenly chime alarms.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else if (nextMedicine == null) {
                        StatusPill(
                            text = "All medicines taken for today",
                            containerColor = PositiveEmeraldContainer,
                            contentColor = PositiveEmerald,
                            icon = Icons.Default.CheckCircle,
                        )
                    } else {
                        val catLabel = MedicineCategory.entries
                            .firstOrNull { it.name == nextMedicine.category }?.label ?: "Medicine"
                        val timeText = String.format(
                            Locale.US,
                            "%02d:%02d",
                            nextMedicine.reminderHour,
                            nextMedicine.reminderMinute,
                        )
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Medication,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(30.dp),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${nextMedicine.name} • $catLabel",
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${nextMedicine.dosage} at $timeText",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = { onMarkMedicineTaken(nextMedicine.id) },
                                    modifier = Modifier.testTag("home_mark_medicine_taken"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                    ),
                                ) {
                                    Text("Taken", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isTabletTwoCol) {
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f)) {
                        fluidLogCard()
                    }
                    androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f)) {
                        medicineScheduleCard()
                    }
                }
            }
        } else {
            item { fluidLogCard() }
            item { medicineScheduleCard() }
        }

        // 4. Quick Actions Grid (OCR Machine Scanner, PDF Export, Labs, Budget)
        item {
            SectionTitleRow(
                title = "Clinical & Care Tools",
                subtitle = "One-tap access during dialysis or clinic visits",
            )
            Spacer(Modifier.height(10.dp))
            if (wideToolRow) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ActionShortcutCard(
                        icon = Icons.Default.DocumentScanner,
                        title = "Scan",
                        subtitle = "Fresenius OCR",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = onOpenScanner,
                        modifier = Modifier.weight(1f).testTag("home_shortcut_scan"),
                    )
                    ActionShortcutCard(
                        icon = Icons.Default.PictureAsPdf,
                        title = "Export PDF",
                        subtitle = "Doctor Report",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = onExportPdf,
                        modifier = Modifier.weight(1f).testTag("home_shortcut_pdf"),
                    )
                    ActionShortcutCard(
                        icon = Icons.Default.Biotech,
                        title = "Labs",
                        subtitle = latestLab?.creatinineMgDl?.let { "Cr $it mg/dL" } ?: "Add panel",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        onClick = onOpenLabs,
                        modifier = Modifier.weight(1f).testTag("home_shortcut_labs"),
                    )
                    ActionShortcutCard(
                        icon = Icons.Default.AccountBalanceWallet,
                        title = "Budget",
                        subtitle = "${settings.currencyCode} ${String.format(Locale.US, "%.0f", currentMonthExpenses)} mo",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = onOpenBudget,
                        modifier = Modifier.weight(1f).testTag("home_shortcut_budget"),
                    )
                }
            } else {
                Column {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ActionShortcutCard(
                            icon = Icons.Default.DocumentScanner,
                            title = "Scan Machine",
                            subtitle = "Fresenius OCR",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            onClick = onOpenScanner,
                            modifier = Modifier.weight(1f).testTag("home_shortcut_scan"),
                        )
                        ActionShortcutCard(
                            icon = Icons.Default.PictureAsPdf,
                            title = "Export PDF",
                            subtitle = "Doctor Report",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            onClick = onExportPdf,
                            modifier = Modifier.weight(1f).testTag("home_shortcut_pdf"),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ActionShortcutCard(
                            icon = Icons.Default.Biotech,
                            title = "Lab Results",
                            subtitle = latestLab?.creatinineMgDl?.let { "Cr $it mg/dL" } ?: "Add panel",
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            onClick = onOpenLabs,
                            modifier = Modifier.weight(1f).testTag("home_shortcut_labs"),
                        )
                        ActionShortcutCard(
                            icon = Icons.Default.AccountBalanceWallet,
                            title = "Care Budget",
                            subtitle = "${settings.currencyCode} ${String.format(Locale.US, "%.0f", currentMonthExpenses)} mo",
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = onOpenBudget,
                            modifier = Modifier.weight(1f).testTag("home_shortcut_budget"),
                        )
                    }
                }
            }
        }

        // 5. Latest Dialysis Session Snapshot
        if (latestSession != null) {
            item {
                val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenScanner() }
                        .testTag("home_latest_session_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.MonitorHeart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(32.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Last Session: ${latestSession.machineModel}",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "${dateFmt.format(Date(latestSession.sessionDateMillis))} • Qb ${latestSession.bloodFlowQb ?: "-"} • UF ${latestSession.ufRemovedMl ?: latestSession.ufGoalMl ?: "-"} mL",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // 6. Daily Comfort & Mercy Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenComfort() }
                    .testTag("home_comfort_card"),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Comfort & Mercy • ${dailyVerse.surahRef}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = dailyVerse.translation,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Tap to read Quranic verses on healing & the resilience of the Prophets (AS)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun QuickSipButton(
    label: String,
    sub: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.height(54.dp),
        shape = MaterialTheme.shapes.medium,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ActionShortcutCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(imageVector = icon, contentDescription = title, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
