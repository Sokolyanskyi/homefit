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

/** Приём будильника отдыха: единственное место, где рождается уведомление. */
class RestAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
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
            context, 0, launch,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val notification = NotificationCompat.Builder(context, HomeFitApp.CHANNEL_REST)
            .setSmallIcon(R.drawable.ic_stat_homefit)
            .setContentTitle("Отдых закончен 💪")
            .setContentText("Пора к снаряду — следующий подход ждёт!")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Пора к снаряду — следующий подход ждёт!\nНе забудь зафиксировать результат в подходе.")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()
        manager.notify(REST_NOTIFICATION_ID, notification)
    }

    companion object {
        const val REST_NOTIFICATION_ID = 42
    }
}
