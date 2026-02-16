package com.project.childmonitoringapp.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import android.app.usage.UsageStats
import android.app.usage.UsageStatsManager
import android.content.Context
import android.provider.Settings
import java.util.*
import com.project.childmonitoringapp.R

class MonitoringService : Service() {

    private val CHANNEL_ID = "monitoring_channel"

    override fun onCreate() {
        super.onCreate()

        android.util.Log.d("SERVICE_DEBUG", "Monitoring Service Created")

        createNotificationChannel()

        startForeground(1, createNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {

        if (!checkUsageStatsPermission()) {
            android.util.Log.d("USAGE_DEBUG", "Usage permission not granted")

            val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        } else {
            android.util.Log.d("USAGE_DEBUG", "Usage permission granted")
            fetchUsageStats()
        }

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Child Monitoring Active")
            .setContentText("Monitoring device usage in background")
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Monitoring Service Channel",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun checkUsageStatsPermission(): Boolean {
        val appOps = getSystemService(Context.APP_OPS_SERVICE) as android.app.AppOpsManager
        val mode = appOps.checkOpNoThrow(
            android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            packageName
        )
        return mode == android.app.AppOpsManager.MODE_ALLOWED
    }

    private fun fetchUsageStats() {
        val usageStatsManager =
            getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

        val endTime = System.currentTimeMillis()
        val startTime = endTime - 1000 * 60 * 60  // Last 1 hour

        val stats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            startTime,
            endTime
        )

        if (stats.isNullOrEmpty()) {
            android.util.Log.d("USAGE_DEBUG", "No usage stats available")
            return
        }

        var totalScreenTime = 0L

        for (usage in stats) {
            totalScreenTime += usage.totalTimeInForeground
        }

        val minutes = totalScreenTime / (1000 * 60)

        android.util.Log.d("USAGE_DEBUG", "Total Screen Time: $minutes minutes")

        if (minutes >= 30) {
            showWarningNotification(minutes)
        }
    }

    private fun showWarningNotification(minutes: Long) {

        val notification = NotificationCompat.Builder(this, "monitoring_channel")
            .setContentTitle("⚠ Screen Time Limit Exceeded")
            .setContentText("Used $minutes minutes in last hour")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(2, notification)
    }




}
