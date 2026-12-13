package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.audio.ChimePlayer
import com.example.data.local.GurdaSaathiDatabase
import com.example.data.preferences.SettingsPreferences
import com.example.data.repository.GurdaRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MedicineAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = SettingsPreferences(context).getSnapshot()
                val db = GurdaSaathiDatabase.getInstance(context)
                val repo = GurdaRepository(db)

                when (action) {
                    ACTION_MEDICINE_ALARM -> {
                        val medId = intent.getLongExtra(EXTRA_MEDICINE_ID, -1L)
                        val name = intent.getStringExtra(EXTRA_MEDICINE_NAME) ?: "Medicine"
                        val dosage = intent.getStringExtra(EXTRA_DOSAGE) ?: ""
                        val category = intent.getStringExtra(EXTRA_CATEGORY) ?: "Medicine"
                        val instructions = intent.getStringExtra(EXTRA_INSTRUCTIONS) ?: ""
                        val isSnooze = intent.getBooleanExtra(EXTRA_IS_SNOOZE, false)

                        NotificationHelper.showMedicineReminderNotification(
                            context = context,
                            medicineId = medId,
                            medicineName = name,
                            dosage = dosage,
                            categoryLabel = category,
                            instructions = instructions,
                            playChime = prefs.notificationChimeEnabled,
                        )
                        if (prefs.notificationChimeEnabled) {
                            ChimePlayer.playNotificationChime(context, prefs.chimeVolume)
                        }
                        if (!isSnooze && medId > 0L) {
                            repo.getMedicineById(medId)?.let { med ->
                                if (med.reminderEnabled) {
                                    MedicineAlarmScheduler.scheduleMedicine(context, med)
                                }
                            }
                        }
                    }

                    ACTION_MARK_TAKEN -> {
                        val medId = intent.getLongExtra(EXTRA_MEDICINE_ID, -1L)
                        if (medId > 0L) {
                            repo.markMedicineTakenToday(medId)
                            NotificationManagerCompat.from(context).cancel(medId.toInt() + 1000)
                        }
                    }

                    ACTION_SNOOZE -> {
                        val medId = intent.getLongExtra(EXTRA_MEDICINE_ID, -1L)
                        val name = intent.getStringExtra(EXTRA_MEDICINE_NAME) ?: "Medicine"
                        val dosage = intent.getStringExtra(EXTRA_DOSAGE) ?: ""
                        val category = intent.getStringExtra(EXTRA_CATEGORY) ?: "Medicine"
                        val instructions = intent.getStringExtra(EXTRA_INSTRUCTIONS) ?: ""
                        if (medId > 0L) {
                            NotificationManagerCompat.from(context).cancel(medId.toInt() + 1000)
                            MedicineAlarmScheduler.scheduleSnooze(
                                context = context,
                                medicineId = medId,
                                name = name,
                                dosage = dosage,
                                categoryLabel = category,
                                instructions = instructions,
                                delayMinutes = 15,
                            )
                        }
                    }

                    ACTION_FLUID_REMINDER -> {
                        val hours = intent.getIntExtra(EXTRA_INTERVAL_HOURS, 3)
                        NotificationHelper.showFluidCheckInNotification(
                            context = context,
                            playChime = prefs.notificationChimeEnabled,
                        )
                        if (prefs.hydrationReminderEnabled) {
                            MedicineAlarmScheduler.scheduleHydrationCheckIn(context, true, hours)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_MEDICINE_ALARM = "com.example.action.MEDICINE_ALARM"
        const val ACTION_MARK_TAKEN = "com.example.action.MARK_TAKEN"
        const val ACTION_SNOOZE = "com.example.action.SNOOZE"
        const val ACTION_FLUID_REMINDER = "com.example.action.FLUID_REMINDER"

        const val EXTRA_MEDICINE_ID = "extra_medicine_id"
        const val EXTRA_MEDICINE_NAME = "extra_medicine_name"
        const val EXTRA_DOSAGE = "extra_dosage"
        const val EXTRA_CATEGORY = "extra_category"
        const val EXTRA_INSTRUCTIONS = "extra_instructions"
        const val EXTRA_IS_SNOOZE = "extra_is_snooze"
        const val EXTRA_INTERVAL_HOURS = "extra_interval_hours"
    }
}
