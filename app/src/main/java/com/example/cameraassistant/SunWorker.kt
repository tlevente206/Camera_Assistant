package com.example.cameraassistant

import android.annotation.SuppressLint
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.*
import org.shredzone.commons.suncalc.SunTimes
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import kotlin.math.max


class SunWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    @SuppressLint("MissingPermission")
    override suspend fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences("CameraAssistantPrefs", Context.MODE_PRIVATE)
        val warningMinutes = prefs.getFloat("sunset_warning", 45f).toInt()

        val builder = NotificationCompat.Builder(applicationContext, "SUN_CHANNEL")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentTitle("🌄 Aranyóra figyelmeztetés!")
            .setContentText("A naplemente $warningMinutes perc múlva kezdődik. Ideje előkészíteni a kamerát a helyszínen!")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        NotificationManagerCompat.from(applicationContext).notify(2001, builder.build())

        NotificationScheduler.scheduleSunsetNotification(applicationContext)

        return Result.success()
    }
}

object NotificationScheduler {
    fun scheduleSunsetNotification(context: Context) {
        val prefs = context.getSharedPreferences("CameraAssistantPrefs", Context.MODE_PRIVATE)

        if (!prefs.getBoolean("notifications", true)) {
            WorkManager.getInstance(context).cancelUniqueWork("SunsetWork")
            return
        }

        val warningMinutes = prefs.getFloat("sunset_warning", 45f).toLong()

        val lat = 47.4979
        val lng = 19.0402

        val now = ZonedDateTime.now()
        var sunTimes = SunTimes.compute().at(lat, lng).on(now).execute()
        var sunset = sunTimes.set

        if (sunset != null && now.isAfter(sunset.minusMinutes(warningMinutes))) {
            sunTimes = SunTimes.compute().at(lat, lng).on(now.plusDays(1)).execute()
            sunset = sunTimes.set
        }

        if (sunset != null) {
            val notifyTime = sunset.minusMinutes(warningMinutes)
            val delayInMinutes = max(0, Duration.between(now, notifyTime).toMinutes())

            val workRequest = OneTimeWorkRequestBuilder<SunWorker>()
                .setInitialDelay(delayInMinutes, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "SunsetWork",
                ExistingWorkPolicy.REPLACE,
                workRequest
            )
        }
    }
}