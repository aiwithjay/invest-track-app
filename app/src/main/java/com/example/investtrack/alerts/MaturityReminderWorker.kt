package com.example.investtrack.alerts

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.investtrack.MainActivity
import com.example.investtrack.R
import com.example.investtrack.data.AppDatabase

class MaturityReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return Result.success()

        val now = System.currentTimeMillis()
        val soon = now + 7L * 24 * 60 * 60 * 1000
        val due = AppDatabase.get(applicationContext)
            .investmentDao()
            .getMaturingBetween(now, soon)

        due.forEachIndexed { index, investment ->
            val intent = Intent(applicationContext, MainActivity::class.java)
            val pending = PendingIntent.getActivity(
                applicationContext,
                1000 + index,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(applicationContext, "reminders_channel")
                .setSmallIcon(R.drawable.ic_launcher)
                .setContentTitle("Investment maturing soon")
                .setContentText("${investment.name} matures within 7 days")
                .setContentIntent(pending)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(applicationContext).notify(2000 + index, notification)
        }
        return Result.success()
    }
}
