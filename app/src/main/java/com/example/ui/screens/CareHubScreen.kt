package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.FluidEntryEntity
import com.example.data.local.LabResultEntity
import com.example.data.local.MedicalHistoryEntity
import com.example.data.local.MedicineEntity
import com.example.data.preferences.AppSettings
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CareHubScreen(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    settings: AppSettings,
    todayFluids: List<FluidEntryEntity>,
    allFluids: List<FluidEntryEntity>,
    medicines: List<MedicineEntity>,
    labs: List<LabResultEntity>,
    history: MedicalHistoryEntity?,
    onAddFluid: (Int, String, String) -> Unit,
    onDeleteFluid: (Long) -> Unit,
    onSaveMedicine: (MedicineEntity) -> Unit,
    onMarkMedicineTaken: (Long) -> Unit,
    onToggleMedicineReminder: (MedicineEntity, Boolean) -> Unit,
    onDeleteMedicine: (Long) -> Unit,
    onTestChime: () -> Unit,
    onAddLabResult: (LabResultEntity) -> Unit,
    onDeleteLabResult: (Long) -> Unit,
    onSaveMedicalHistory: (MedicalHistoryEntity) -> Unit,
    onExportPdf: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = listOf("Fluids", "Medicines", "Labs & History")
    val coercedTab = selectedTab.coerceIn(0, tabs.lastIndex)
    val pagerState = rememberPagerState(initialPage = coercedTab) { tabs.size }
    val scope = rememberCoroutineScope()

    LaunchedEffect(coercedTab) {
        if (pagerState.currentPage != coercedTab) {
            pagerState.animateScrollToPage(coercedTab)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .drop(1)
            .collect { settled ->
                if (settled != coercedTab) {
                    onSelectTab(settled)
                }
            }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            tabs.forEachIndexed { index, title ->
                val isSelected = pagerState.currentPage == index
                SegmentedButton(
                    selected = isSelected,
                    onClick = {
                        onSelectTab(index)
                        scope.launch { pagerState.animateScrollToPage(index) }
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                    modifier = Modifier.testTag("care_tab_$index"),
                ) {
                    Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) { page ->
            when (page) {
                0 -> CareFluidsTab(
                    todayFluids = todayFluids,
                    allFluids = allFluids,
                    dailyLimitMl = settings.dailyFluidLimitMl,
                    onAddFluid = onAddFluid,
                    onDeleteFluid = onDeleteFluid,
                )

                1 -> CareMedicinesTab(
                    medicines = medicines,
                    onSaveMedicine = onSaveMedicine,
                    onMarkTakenToday = onMarkMedicineTaken,
                    onToggleReminder = onToggleMedicineReminder,
                    onDeleteMedicine = onDeleteMedicine,
                    onTestChime = onTestChime,
                )

                else -> CareLabsHistoryTab(
                    labs = labs,
                    history = history,
                    onAddLabResult = onAddLabResult,
                    onDeleteLabResult = onDeleteLabResult,
                    onSaveMedicalHistory = onSaveMedicalHistory,
                    onExportPdf = onExportPdf,
                )
            }
        }
    }
}
