package com.homefit.app.notify

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.homefit.app.HomeFitApp
import com.homefit.app.MainActivity
import com.homefit.app.R
import com.homefit.app.util.Formatters
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Приёмник недельного напоминания о весе: показывает уведомление, если вес
 * за текущую неделю ещё не записан, и всегда переставляет будильник на
 * следующий понедельник. Так же ловит BOOT_COMPLETED — будильники не
 * переживают перезагрузку, расписание надо восстанавливать.
 */
class WeightReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as HomeFitApp
        val pending = goAsync()
        app.applicationScope.launch {
            try {
                val enabled = app.settingsRepository.weightRemindersEnabled.first()
                if (!enabled) {
                    WeightReminder.cancel(context)
                    return@launch
                }
                if (intent.action == Intent.ACTION_BOOT_COMPLETED) return@launch

                // Напоминаем, только если вес за эту неделю ещё не записан:
                // последний по времени взвешивания — надёжный признак недели.
                val latest = app.weightRepository.latest()
                val thisWeekHasEntry = latest != null &&
                    Formatters.toLocalDate(latest.recordedAt) >= Formatters.mondayOfWeek(LocalDate.now())
                if (!thisWeekHasEntry) notify(context)
            } finally {
                WeightReminder.scheduleNext(context)
                pending.finish()
            }
        }
    }

    private fun notify(context: Context) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val launch = Intent(context, MainActivity::class.java)
            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val contentIntent = PendingIntent.getActivity(
            context, 1043, launch,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val notification = NotificationCompat.Builder(context, HomeFitApp.CHANNEL_WEIGHT)
            .setSmallIcon(R.drawable.ic_stat_homefit)
            .setContentTitle("Пора взвеситься ⚖️")
            .setContentText("Запиши вес за эту неделю — на графике появится новая точка.")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Запиши вес за эту неделю — на графике появится новая точка.\n" +
                        "Лучше взвешиваться в одно и то же время: утром, натощак, после туалета.")
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val NOTIFICATION_ID = 43
    }
}
