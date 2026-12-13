package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.MedicineCategory
import com.example.data.local.MedicineEntity
import java.util.Calendar

object MedicineAlarmScheduler {
    private const val HYDRATION_REQUEST_CODE = 8801

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleMedicine(context: Context, medicine: MedicineEntity) {
        cancelMedicine(context, medicine.id)
        if (!medicine.reminderEnabled || medicine.id <= 0L) return

        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, medicine.reminderHour)
            set(Calendar.MINUTE, medicine.reminderMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis + 1000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val categoryLabel = MedicineCategory.entries
            .firstOrNull { it.name == medicine.category }?.label ?: "Medicine"

        val intent = Intent(context, MedicineAlarmReceiver::class.java).apply {
            action = MedicineAlarmReceiver.ACTION_MEDICINE_ALARM
            putExtra(MedicineAlarmReceiver.EXTRA_MEDICINE_ID, medicine.id)
            putExtra(MedicineAlarmReceiver.EXTRA_MEDICINE_NAME, medicine.name)
            putExtra(MedicineAlarmReceiver.EXTRA_DOSAGE, medicine.dosage)
            putExtra(MedicineAlarmReceiver.EXTRA_CATEGORY, categoryLabel)
            putExtra(MedicineAlarmReceiver.EXTRA_INSTRUCTIONS, medicine.instructions)
        }

        val pending = PendingIntent.getBroadcast(
            context,
            medicine.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        scheduleAtMillis(context, target.timeInMillis, pending)
    }

    fun scheduleSnooze(
        context: Context,
        medicineId: Long,
        name: String,
        dosage: String,
        categoryLabel: String,
        instructions: String,
        delayMinutes: Int = 15,
    ) {
        val intent = Intent(context, MedicineAlarmReceiver::class.java).apply {
            action = MedicineAlarmReceiver.ACTION_MEDICINE_ALARM
            putExtra(MedicineAlarmReceiver.EXTRA_MEDICINE_ID, medicineId)
            putExtra(MedicineAlarmReceiver.EXTRA_MEDICINE_NAME, name)
            putExtra(MedicineAlarmReceiver.EXTRA_DOSAGE, dosage)
            putExtra(MedicineAlarmReceiver.EXTRA_CATEGORY, categoryLabel)
            putExtra(MedicineAlarmReceiver.EXTRA_INSTRUCTIONS, instructions)
            putExtra(MedicineAlarmReceiver.EXTRA_IS_SNOOZE, true)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            (medicineId * 10 + 3).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAt = System.currentTimeMillis() + delayMinutes * 60_000L
        scheduleAtMillis(context, triggerAt, pending)
    }

    fun cancelMedicine(context: Context, medicineId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, MedicineAlarmReceiver::class.java).apply {
            action = MedicineAlarmReceiver.ACTION_MEDICINE_ALARM
        }
        val pending = PendingIntent.getBroadcast(
            context,
            medicineId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }

    fun scheduleHydrationCheckIn(context: Context, enabled: Boolean, intervalHours: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, MedicineAlarmReceiver::class.java).apply {
            action = MedicineAlarmReceiver.ACTION_FLUID_REMINDER
            putExtra(MedicineAlarmReceiver.EXTRA_INTERVAL_HOURS, intervalHours)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            HYDRATION_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pending)
        if (enabled) {
            val triggerAt = System.currentTimeMillis() + intervalHours.coerceIn(1, 12) * 3_600_000L
            scheduleAtMillis(context, triggerAt, pending)
        }
    }

    private fun scheduleAtMillis(context: Context, triggerAtMillis: Long, pending: PendingIntent) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        }
    }
}
