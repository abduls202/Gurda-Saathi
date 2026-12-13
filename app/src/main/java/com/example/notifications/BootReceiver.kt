package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.GurdaSaathiDatabase
import com.example.data.preferences.SettingsPreferences
import com.example.data.repository.GurdaRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = GurdaRepository(GurdaSaathiDatabase.getInstance(context))
                repo.getAllMedicinesSnapshot()
                    .filter { it.reminderEnabled }
                    .forEach { MedicineAlarmScheduler.scheduleMedicine(context, it) }

                val prefs = SettingsPreferences(context).getSnapshot()
                if (prefs.hydrationReminderEnabled) {
                    MedicineAlarmScheduler.scheduleHydrationCheckIn(
                        context = context,
                        enabled = true,
                        intervalHours = prefs.hydrationReminderHours,
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
