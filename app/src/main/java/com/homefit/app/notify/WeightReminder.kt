package com.homefit.app.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.DayOfWeek
import java.time.LocalDateTime

/**
 * Недельное напоминание «пора взвеситься»: понедельник, 9 утра.
 *
 * Как и отдых, живёт в AlarmManager и переживает выгрузку процесса.
 * Будильник одноразовый: после срабатывания приёмник ставит следующий.
 * Смена недели у приложения (старт процесса) тоже переставляет будильник
 * на ближайший понедельник — так расписание самовосстанавливается.
 */
object WeightReminder {

    private const val REQUEST_CODE = 43

    /**
     * Ближайший понедельник 09:00 по локальному времени.
     * Если сегодня понедельник и 9 утра ещё нет — берём сегодня,
     * иначе — понедельник следующей недели. Чистая функция без Android:
     * проверяется юнит-тестом.
     */
    fun nextMonday9(now: LocalDateTime): LocalDateTime {
        val today9 = now.toLocalDate().atTime(9, 0)
        return if (now.dayOfWeek == DayOfWeek.MONDAY && now.isBefore(today9)) {
            today9
        } else {
            now.toLocalDate()
                .minusDays((now.dayOfWeek.value - 1).toLong())
                .plusWeeks(1)
                .atTime(9, 0)
        }
    }

    /** Ставит будильник на ближайший понедельник 9:00. */
    fun scheduleNext(context: Context) {
        val trigger = nextMonday9(LocalDateTime.now())
        scheduleAt(context, trigger.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli())
    }

    fun scheduleAt(context: Context, triggerAtMs: Long) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = pendingIntent(context)
        // Точность до минуты тут не критична: напоминание может задержаться на
        // несколько минут в Doze — это нормально. Точный будильник используем,
        // если разрешение уже выдано (тот же подход, что у таймера отдыха).
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
        if (exact) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pending)
        } else {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pending)
        }
    }

    fun cancel(context: Context) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        manager.cancel(pendingIntent(context))
    }

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, WeightReminderReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
