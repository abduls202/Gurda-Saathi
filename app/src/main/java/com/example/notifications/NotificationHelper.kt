package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object NotificationHelper {
    const val CHANNEL_MEDICINE = "gurda_medicine_alarms_v1"
    const val CHANNEL_FLUID = "gurda_fluid_reminders_v1"

    fun chimeUri(context: Context): Uri = Uri.parse(
        "${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/${R.raw.chime_notification}"
    )

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val soundUri = chimeUri(context)
        val alarmAudio = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val notifAudio = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val medChannel = NotificationChannel(
            CHANNEL_MEDICINE,
            context.getString(R.string.notification_channel_medicine_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_medicine_desc)
            enableVibration(true)
            setSound(soundUri, alarmAudio)
        }

        val fluidChannel = NotificationChannel(
            CHANNEL_FLUID,
            context.getString(R.string.notification_channel_fluid_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notification_channel_fluid_desc)
            enableVibration(true)
            setSound(soundUri, notifAudio)
        }

        manager.createNotificationChannel(medChannel)
        manager.createNotificationChannel(fluidChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showMedicineReminderNotification(
        context: Context,
        medicineId: Long,
        medicineName: String,
        dosage: String,
        categoryLabel: String,
        instructions: String,
        playChime: Boolean,
    ) {
        createChannels(context)
        if (!hasNotificationPermission(context)) return

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_tab", "care_medicines")
        }
        val contentPending = PendingIntent.getActivity(
            context,
            medicineId.toInt(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markTakenIntent = Intent(context, MedicineAlarmReceiver::class.java).apply {
            action = MedicineAlarmReceiver.ACTION_MARK_TAKEN
            putExtra(MedicineAlarmReceiver.EXTRA_MEDICINE_ID, medicineId)
            putExtra(MedicineAlarmReceiver.EXTRA_MEDICINE_NAME, medicineName)
        }
        val markTakenPending = PendingIntent.getBroadcast(
            context,
            (medicineId * 10 + 1).toInt(),
            markTakenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, MedicineAlarmReceiver::class.java).apply {
            action = MedicineAlarmReceiver.ACTION_SNOOZE
            putExtra(MedicineAlarmReceiver.EXTRA_MEDICINE_ID, medicineId)
            putExtra(MedicineAlarmReceiver.EXTRA_MEDICINE_NAME, medicineName)
            putExtra(MedicineAlarmReceiver.EXTRA_DOSAGE, dosage)
            putExtra(MedicineAlarmReceiver.EXTRA_CATEGORY, categoryLabel)
            putExtra(MedicineAlarmReceiver.EXTRA_INSTRUCTIONS, instructions)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context,
            (medicineId * 10 + 2).toInt(),
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val detailLine = buildString {
            append("Time to take your $categoryLabel: $medicineName ($dosage)")
            if (instructions.isNotBlank()) append(" • $instructions")
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_MEDICINE)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("Medicine Reminder: $medicineName")
            .setContentText("Take $dosage ($categoryLabel) now")
            .setStyle(NotificationCompat.BigTextStyle().bigText(detailLine))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .addAction(0, "Mark Taken", markTakenPending)
            .addAction(0, "Snooze 15m", snoozePending)

        if (playChime) {
            builder.setSound(chimeUri(context))
        } else {
            builder.setSilent(true)
        }

        try {
            NotificationManagerCompat.from(context).notify(medicineId.toInt() + 1000, builder.build())
        } catch (_: SecurityException) {
        }
    }

    fun showFluidCheckInNotification(context: Context, playChime: Boolean) {
        createChannels(context)
        if (!hasNotificationPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            9001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_FLUID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("Gurda Saathi Fluid Check-In")
            .setContentText("Remember to log your sips and stay comfortably within your daily fluid allowance.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pending)

        if (playChime) {
            builder.setSound(chimeUri(context))
        } else {
            builder.setSilent(true)
        }

        try {
            NotificationManagerCompat.from(context).notify(9001, builder.build())
        } catch (_: SecurityException) {
        }
    }
}
