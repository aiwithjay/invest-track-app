package com.example.investtrack

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.investtrack.alerts.MaturityReminderWorker
import java.util.concurrent.TimeUnit

class InvestTrackApp : Application() {
    override fun onCreate() {
        super.onCreate()
        createChannels()
        val request = PeriodicWorkRequestBuilder<MaturityReminderWorker>(24, TimeUnit.HOURS).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "maturity-reminder-check",
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(
                NotificationChannel(
                    "credits_channel",
                    "Investment credits",
                    NotificationManager.IMPORTANCE_HIGH
                )
            )
            manager.createNotificationChannel(
                NotificationChannel(
                    "reminders_channel",
                    "Investment reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }
    }
}
