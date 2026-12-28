package com.example.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.StudyProgressSummary

/**
 * Manages weekly study progress & reply summary notifications for Noviq.
 */
object StudyNotificationManager {

    const val CHANNEL_ID = "noviq_weekly_progress"
    const val REMINDER_CHANNEL_ID = "noviq_study_reminders"
    private const val NOTIFICATION_ID_WEEKLY = 1601
    private const val NOTIFICATION_ID_TASK_BASE = 1700

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Resumen semanal de estudio",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Notificaciones con tu progreso semanal, racha y respuestas de estudio en Noviq."
                }
                manager.createNotificationChannel(channel)
            }
            if (manager.getNotificationChannel(REMINDER_CHANNEL_ID) == null) {
                val reminderChannel = NotificationChannel(
                    REMINDER_CHANNEL_ID,
                    "Recordatorios de estudio",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Avisos para tus tareas, exámenes y exposiciones pendientes en Noviq."
                }
                manager.createNotificationChannel(reminderChannel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun buildWeeklySummaryBody(
        summary: StudyProgressSummary?,
        totalSessions: Int,
        totalMessages: Long
    ): String {
        val weeklyMin = (summary?.last7Days?.sumOf { it.totalMinutes.toDouble() } ?: 0.0).toInt()
        val topSubject = summary?.subjectSlices?.maxByOrNull { it.totalSeconds }?.subject?.displayName
            ?: "Matemática"
        val streak = summary?.currentStreakDays ?: 0
        val replies = maxOf(summary?.totalMessages ?: 0L, totalMessages)
        return "Esta semana acumulaste $weeklyMin min de estudio (materia líder: $topSubject), $replies respuestas de Noviq en $totalSessions chats y una racha de $streak días."
    }

    fun showWeeklySummaryNotification(
        context: Context,
        summary: StudyProgressSummary? = null,
        totalSessions: Int = 0,
        totalMessages: Long = 0L
    ): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        ensureChannel(context)

        val body = buildWeeklySummaryBody(summary, totalSessions, totalMessages)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_noviq_fg_white)
            .setContentTitle("Tu resumen semanal en Noviq")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_WEEKLY, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun showStudyTaskReminderNotification(
        context: Context,
        taskTitle: String,
        subjectName: String,
        dueLabel: String
    ): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        ensureChannel(context)

        val cleanTitle = taskTitle.trim().ifBlank { "Pendiente de estudio" }
        val body = "$subjectName · Meta: $dueLabel. Abre Noviq para repasar paso a paso o usar tus fichas."
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_TASK_BASE,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, REMINDER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_noviq_fg_white)
            .setContentTitle("Recordatorio: $cleanTitle")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val notifId = NOTIFICATION_ID_TASK_BASE + (cleanTitle.hashCode() and 0xFF)
        return try {
            NotificationManagerCompat.from(context).notify(notifId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
