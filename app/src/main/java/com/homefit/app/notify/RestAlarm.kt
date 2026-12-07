package com.homefit.app.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * Будильник окончания отдыха.
 *
 * Раньше уведомление слал корутин внутри ViewModel — и терялось, как только
 * система выгружала процесс (HyperOS делает это охотно). Теперь дедлайн живёт
 * в AlarmManager: он переживает и сворачивание, и убийство процесса.
 */
object RestAlarm {

    private const val REQUEST_CODE = 42

    fun schedule(context: Context, seconds: Int) {
        if (seconds <= 0) return
        scheduleAt(context, System.currentTimeMillis() + seconds * 1000L)
    }

    /**
     * Дедлайн в wall-clock времени: совпадает с тем, что сохраняется в
     * DataStore, и переживает не только выгрузку процесса, но и перезагрузку.
     */
    fun scheduleAt(context: Context, triggerAtMs: Long) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = pendingIntent(context)
        // Точный будильник на Android 12+ требует разрешения; без него —
        // неточный, но всё равно переживающий выгрузку процесса.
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
        val intent = Intent(context, RestAlarmReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
