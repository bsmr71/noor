package com.noor.islamicapp

import android.app.AlarmManager
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.io.File
import java.util.Calendar

class PrayerForegroundService : Service() {

    companion object {
        const val ACTION_START_OR_UPDATE = "com.noor.islamicapp.ACTION_START_OR_UPDATE"
        const val ACTION_PLAY_ADZAN = "com.noor.islamicapp.ACTION_PLAY_ADZAN"
        const val ACTION_STOP_ADZAN = "com.noor.islamicapp.ACTION_STOP_ADZAN"
        const val ACTION_STOP_COUNTDOWN = "com.noor.islamicapp.ACTION_STOP_COUNTDOWN"

        private var activePlayer: MediaPlayer? = null
        private var wakeLock: PowerManager.WakeLock? = null

        fun stopAdzanPlayer() {
            try {
                activePlayer?.stop()
                activePlayer?.release()
                activePlayer = null
            } catch (e: Exception) {
                e.printStackTrace()
            }
            try {
                if (wakeLock?.isHeld == true) {
                    wakeLock?.release()
                }
                wakeLock = null
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        fun startOrUpdate(context: Context) {
            try {
                val prefs = context.getSharedPreferences("noor_alarms", Context.MODE_PRIVATE)
                val countdownEnabled = prefs.getBoolean("countdownEnabled", true)
                if (!countdownEnabled) return

                val intent = Intent(context, PrayerForegroundService::class.java).apply {
                    action = ACTION_START_OR_UPDATE
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        fun stopCountdownService(context: Context) {
            try {
                val intent = Intent(context, PrayerForegroundService::class.java).apply {
                    action = ACTION_STOP_COUNTDOWN
                }
                context.startService(intent)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private val periodicRefresh = object : Runnable {
        override fun run() {
            try {
                val prefs = getSharedPreferences("noor_alarms", Context.MODE_PRIVATE)
                if (prefs.getBoolean("countdownEnabled", true)) {
                    val notif = buildCountdownNotification()
                    NotificationManagerCompat.from(this@PrayerForegroundService)
                        .notify(PrayerNotificationModule.NOTIFICATION_COUNTDOWN_ID, notif)
                    handler.postDelayed(this, 60_000L)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        PrayerNotificationModule.ensureChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        PrayerNotificationModule.ensureChannels(this)
        val action = intent?.action ?: ACTION_START_OR_UPDATE

        when (action) {
            ACTION_STOP_COUNTDOWN -> {
                handler.removeCallbacks(periodicRefresh)
                if (activePlayer == null) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
                return START_NOT_STICKY
            }

            ACTION_STOP_ADZAN -> {
                stopAdzanPlayer()
                try {
                    NotificationManagerCompat.from(this).cancel(PrayerNotificationModule.NOTIFICATION_ADZAN_ID)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                val prefs = getSharedPreferences("noor_alarms", Context.MODE_PRIVATE)
                if (!prefs.getBoolean("countdownEnabled", true)) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return START_NOT_STICKY
                } else {
                    promoteForeground(buildCountdownNotification(), isPlayingMedia = false)
                }
            }

            ACTION_PLAY_ADZAN -> {
                val prayerName = intent?.getStringExtra(PrayerAlarmReceiver.EXTRA_PRAYER_NAME) ?: "Sholat"
                val prayerKey = intent?.getStringExtra(PrayerAlarmReceiver.EXTRA_PRAYER_KEY) ?: "ashar"
                val prayerTime = intent?.getStringExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TIME) ?: ""
                val cityName = intent?.getStringExtra(PrayerAlarmReceiver.EXTRA_CITY_NAME) ?: "Jakarta"
                val muadzinId = intent?.getStringExtra(PrayerAlarmReceiver.EXTRA_MUADZIN_ID) ?: "mulla"

                // Ensure foreground immediately so Android does not kill service/audio
                promoteForeground(buildCountdownNotification(), isPlayingMedia = true)

                // Acquire WakeLock for 3.5 minutes
                try {
                    val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                    wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Noor::AdzanServiceWakeLock").apply {
                        setReferenceCounted(false)
                        acquire(210_000L)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                // Show heads-up adzan notification & play adzan audio
                showAdzanAlertNotification(prayerName, cityName, prayerTime)
                playAdzanAudio(muadzinId, prayerKey)

                // Reschedule next day's alarms
                PrayerNotificationModule.rescheduleSavedAlarms(this)

                handler.removeCallbacks(periodicRefresh)
                handler.postDelayed(periodicRefresh, 60_000L)
            }

            else -> {
                // ACTION_START_OR_UPDATE
                val notif = buildCountdownNotification()
                promoteForeground(notif, isPlayingMedia = activePlayer != null)
                handler.removeCallbacks(periodicRefresh)
                handler.postDelayed(periodicRefresh, 60_000L)
            }
        }

        return START_STICKY
    }

    private fun promoteForeground(notification: Notification, isPlayingMedia: Boolean) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val type = if (isPlayingMedia) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE or ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                } else {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                }
                startForeground(PrayerNotificationModule.NOTIFICATION_COUNTDOWN_ID, notification, type)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val type = if (isPlayingMedia) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                } else {
                    0
                }
                startForeground(PrayerNotificationModule.NOTIFICATION_COUNTDOWN_ID, notification, type)
            } else {
                startForeground(PrayerNotificationModule.NOTIFICATION_COUNTDOWN_ID, notification)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            try {
                startForeground(PrayerNotificationModule.NOTIFICATION_COUNTDOWN_ID, notification)
            } catch (ex: Exception) {
                ex.printStackTrace()
            }
        }
    }

    private fun playAdzanAudio(muadzinId: String, prayerKey: String) {
        stopAdzanPlayer()
        try {
            var targetMuadzin = muadzinId
            if (prayerKey == "subuh") {
                if (muadzinId == "muzammil") targetMuadzin = "muzammil_fajr"
                else if (muadzinId == "salim_bahanan") targetMuadzin = "salim_bahanan_fajr"
                else if (muadzinId == "syam_elmarusy") targetMuadzin = "syam_elmarusy_fajr"
            }

            val offlineFile = File(filesDir, "noor_offline/muadzin/$targetMuadzin.mp3")
            val player = if (offlineFile.exists() && offlineFile.length() > 10000) {
                MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .build()
                    )
                    setDataSource(offlineFile.absolutePath)
                    prepare()
                }
            } else {
                MediaPlayer.create(this, R.raw.adzan_default)?.apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .build()
                    )
                }
            }

            player?.apply {
                setOnCompletionListener {
                    stopAdzanPlayer()
                    val prefs = getSharedPreferences("noor_alarms", Context.MODE_PRIVATE)
                    if (!prefs.getBoolean("countdownEnabled", true)) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                }
                start()
            }
            activePlayer = player
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun showAdzanAlertNotification(prayerName: String, cityName: String, prayerTime: String) {
        try {
            val openAppIntent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("from_adzan", true)
                putExtra("prayer_name", prayerName)
                putExtra("prayer_time", prayerTime)
            }
            val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val openAppPendingIntent = PendingIntent.getActivity(this, 1002, openAppIntent, pendingFlags)

            val stopIntent = Intent(this, PrayerAlarmReceiver::class.java).apply {
                action = PrayerAlarmReceiver.ACTION_STOP_ADZAN
            }
            val stopPendingIntent = PendingIntent.getBroadcast(this, 1003, stopIntent, pendingFlags)

            val title = "🕌 Waktu Sholat $prayerName Telah Tiba!"
            val timeText = if (prayerTime.isNotEmpty()) " ($prayerTime WIB)" else ""
            val message = "Allahu Akbar! Saatnya menunaikan ibadah sholat $prayerName$timeText untuk wilayah $cityName dan sekitarnya."

            val builder = NotificationCompat.Builder(this, PrayerNotificationModule.CHANNEL_ADZAN_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setDefaults(NotificationCompat.DEFAULT_VIBRATE or NotificationCompat.DEFAULT_LIGHTS)
                .setVibrate(longArrayOf(0, 800, 400, 800, 400, 800))
                .setColor(android.graphics.Color.parseColor("#0F3E36"))
                .setColorized(true)
                .setAutoCancel(true)
                .setContentIntent(openAppPendingIntent)
                .setFullScreenIntent(openAppPendingIntent, true)
                .addAction(android.R.drawable.ic_media_pause, "Hentikan Adzan", stopPendingIntent)
                .addAction(android.R.drawable.ic_menu_view, "Buka Aplikasi", openAppPendingIntent)

            NotificationManagerCompat.from(this).notify(PrayerNotificationModule.NOTIFICATION_ADZAN_ID, builder.build())
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun parseMinutes(timeStr: String): Int {
        val parts = timeStr.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return h * 60 + m
    }

    private fun buildCountdownNotification(): Notification {
        val prefs = getSharedPreferences("noor_alarms", Context.MODE_PRIVATE)
        val cityName = prefs.getString("cityName", "Jakarta") ?: "Jakarta"
        val tSubuh = prefs.getString("timing_subuh", "04:08") ?: "04:08"
        val tDzuhur = prefs.getString("timing_dzuhur", "11:40") ?: "11:40"
        val tAshar = prefs.getString("timing_ashar", "14:57") ?: "14:57"
        val tMaghrib = prefs.getString("timing_maghrib", "17:50") ?: "17:50"
        val tIsya = prefs.getString("timing_isya", "19:02") ?: "19:02"

        val nowCal = Calendar.getInstance()
        val isFriday = nowCal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
        val dzuhurLabel = if (isFriday) "Jum'at" else "Dzuhur"

        val prayers = listOf(
            Triple("subuh", "Subuh", tSubuh),
            Triple("dzuhur", dzuhurLabel, tDzuhur),
            Triple("ashar", "Ashar", tAshar),
            Triple("maghrib", "Maghrib", tMaghrib),
            Triple("isya", "Isya", tIsya)
        )

        val nowMs = System.currentTimeMillis()
        var nextKey = "subuh"
        var nextLabel = "Subuh"
        var nextTimeStr = tSubuh
        var nextTargetMs = 0L
        var prevTargetMs = 0L

        var found = false
        for (i in prayers.indices) {
            val (key, label, timeStr) = prayers[i]
            val mins = parseMinutes(timeStr)
            val targetCal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, mins / 60)
                set(Calendar.MINUTE, mins % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (targetCal.timeInMillis > nowMs) {
                nextKey = key
                nextLabel = label
                nextTimeStr = timeStr
                nextTargetMs = targetCal.timeInMillis

                val prevIdx = if (i == 0) prayers.size - 1 else i - 1
                val prevMins = parseMinutes(prayers[prevIdx].third)
                val prevCal = Calendar.getInstance().apply {
                    if (i == 0) add(Calendar.DAY_OF_YEAR, -1)
                    set(Calendar.HOUR_OF_DAY, prevMins / 60)
                    set(Calendar.MINUTE, prevMins % 60)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                prevTargetMs = prevCal.timeInMillis
                found = true
                break
            }
        }

        if (!found) {
            // After Isya -> next is tomorrow's Subuh
            val subuhMins = parseMinutes(tSubuh)
            val tomorrowSubuh = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, subuhMins / 60)
                set(Calendar.MINUTE, subuhMins % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val isyaMins = parseMinutes(tIsya)
            val todayIsya = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, isyaMins / 60)
                set(Calendar.MINUTE, isyaMins % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            nextKey = "subuh"
            nextLabel = "Subuh"
            nextTimeStr = tSubuh
            nextTargetMs = tomorrowSubuh.timeInMillis
            prevTargetMs = todayIsya.timeInMillis
        }

        val remainingMillis = (nextTargetMs - nowMs).coerceAtLeast(0L)
        val totalMinutes = (remainingMillis / 60_000L).toInt()
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60

        val totalSpan = (nextTargetMs - prevTargetMs).coerceAtLeast(1L)
        val elapsedSpan = (nowMs - prevTargetMs).coerceIn(0L, totalSpan)
        val progressPercent = ((elapsedSpan * 100L) / totalSpan).toInt().coerceIn(0, 100)

        val title = "Menuju Adzan $nextLabel ($nextTimeStr WIB)"
        val message = if (totalMinutes < 60) {
            "± $totalMinutes menit lagi menuju Adzan $nextLabel • Wilayah $cityName"
        } else {
            "± $hours jam $mins menit lagi menuju Adzan $nextLabel • Wilayah $cityName"
        }

        val chronometerBase = SystemClock.elapsedRealtime() + remainingMillis

        val collapsedView = RemoteViews(packageName, R.layout.notification_prayer_collapsed).apply {
            setTextViewText(R.id.notif_collapsed_title, title)
            setTextViewText(R.id.notif_collapsed_subtitle, message)
            setProgressBar(R.id.notif_collapsed_progress, 100, progressPercent, false)
            if (remainingMillis > 0) {
                setChronometer(R.id.notif_collapsed_chronometer, chronometerBase, "%s", true)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    setChronometerCountDown(R.id.notif_collapsed_chronometer, true)
                }
            }
        }

        val expandedView = RemoteViews(packageName, R.layout.notification_prayer_expanded).apply {
            setTextViewText(R.id.notif_expanded_city, "📍 $cityName")
            setTextViewText(R.id.notif_expanded_prayer_name, "Adzan $nextLabel")
            setTextViewText(R.id.notif_expanded_prayer_time, "($nextTimeStr WIB)")
            setTextViewText(R.id.notif_expanded_subtitle, message)
            setProgressBar(R.id.notif_expanded_progress, 100, progressPercent, false)
            if (remainingMillis > 0) {
                setChronometer(R.id.notif_expanded_chronometer, chronometerBase, "%s", true)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    setChronometerCountDown(R.id.notif_expanded_chronometer, true)
                }
            }

            setTextViewText(R.id.time_subuh, tSubuh)
            setTextViewText(R.id.time_dzuhur, tDzuhur)
            setTextViewText(R.id.time_ashar, tAshar)
            setTextViewText(R.id.time_maghrib, tMaghrib)
            setTextViewText(R.id.time_isya, tIsya)

            val pillMap = mapOf(
                "subuh" to Pair(R.id.pill_subuh, R.id.time_subuh),
                "dzuhur" to Pair(R.id.pill_dzuhur, R.id.time_dzuhur),
                "ashar" to Pair(R.id.pill_ashar, R.id.time_ashar),
                "maghrib" to Pair(R.id.pill_maghrib, R.id.time_maghrib),
                "isya" to Pair(R.id.pill_isya, R.id.time_isya)
            )
            for ((key, pair) in pillMap) {
                val (pillId, timeId) = pair
                if (key == nextKey) {
                    setInt(pillId, "setBackgroundResource", R.drawable.bg_notif_badge_active)
                    setTextColor(timeId, android.graphics.Color.parseColor("#002721"))
                } else {
                    setInt(pillId, "setBackgroundResource", R.drawable.bg_notif_badge)
                    setTextColor(timeId, android.graphics.Color.WHITE)
                }
            }
        }

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pendingIntent = PendingIntent.getActivity(this, 0, openIntent, pendingFlags)

        return NotificationCompat.Builder(this, PrayerNotificationModule.CHANNEL_COUNTDOWN_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setColor(android.graphics.Color.parseColor("#0F3E36"))
            .setColorized(true)
            .setContentTitle(title)
            .setContentText(message)
            .setCustomContentView(collapsedView)
            .setCustomBigContentView(expandedView)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(pendingIntent)
            .build()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        try {
            val prefs = getSharedPreferences("noor_alarms", Context.MODE_PRIVATE)
            if (prefs.getBoolean("countdownEnabled", true)) {
                val restartIntent = Intent(applicationContext, PrayerAlarmReceiver::class.java).apply {
                    action = PrayerAlarmReceiver.ACTION_RESTART_SERVICE
                }
                val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
                } else {
                    PendingIntent.FLAG_ONE_SHOT
                }
                val pendingIntent = PendingIntent.getBroadcast(applicationContext, 3001, restartIntent, pendingFlags)
                val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
                alarmManager.set(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    SystemClock.elapsedRealtime() + 1500L,
                    pendingIntent
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(periodicRefresh)
        super.onDestroy()
    }
}
