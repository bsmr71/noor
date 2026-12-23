package com.noor.islamicapp

import android.app.AlarmManager
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Calendar
import java.util.UUID
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

class PrayerForegroundService : Service() {

    companion object {
        const val ACTION_START_OR_UPDATE = "com.noor.islamicapp.ACTION_START_OR_UPDATE"
        const val ACTION_PLAY_ADZAN = "com.noor.islamicapp.ACTION_PLAY_ADZAN"
        const val ACTION_SHOW_PRE_ADZAN = "com.noor.islamicapp.ACTION_SHOW_PRE_ADZAN"
        const val ACTION_STOP_ADZAN = "com.noor.islamicapp.ACTION_STOP_ADZAN"
        const val ACTION_STOP_COUNTDOWN = "com.noor.islamicapp.ACTION_STOP_COUNTDOWN"

        private const val API_BASE_URL = "https://noor.bsmrlab.com/api/v1"
        private const val MOBILE_APP_ID = "com.noor.islamicapp"
        private const val MOBILE_APP_SECRET = "noor_mobile_hmac_9f8e7d6c5b4a39281726354453627180_prod_v1"
        private const val BOOTSTRAP_FALLBACK_SECRET = "change_me_to_long_random_hmac_secret_in_production"
        private const val BROADCAST_POLL_INTERVAL_MS = 3 * 60 * 1000L // 3 minutes

        private var activePlayer: MediaPlayer? = null
        private var wakeLock: PowerManager.WakeLock? = null
        private var audioFocusRequest: AudioFocusRequest? = null
        private var appContextRef: Context? = null

        fun stopAdzanPlayer() {
            try {
                activePlayer?.stop()
                activePlayer?.release()
                activePlayer = null
            } catch (e: Exception) {
                e.printStackTrace()
            }
            try {
                val ctx = appContextRef
                if (ctx != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioFocusRequest != null) {
                    val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    am.abandonAudioFocusRequest(audioFocusRequest!!)
                    audioFocusRequest = null
                }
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

        fun markAdzanFiredToday(context: Context, prayerKey: String) {
            try {
                val cal = Calendar.getInstance()
                val todayKey = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH) + 1}-${cal.get(Calendar.DAY_OF_MONTH)}-$prayerKey"
                context.getSharedPreferences("noor_alarms", Context.MODE_PRIVATE)
                    .edit()
                    .putString("lastFiredAdzanKey", todayKey)
                    .apply()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        fun wasAdzanFiredToday(context: Context, prayerKey: String): Boolean {
            return try {
                val cal = Calendar.getInstance()
                val todayKey = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH) + 1}-${cal.get(Calendar.DAY_OF_MONTH)}-$prayerKey"
                val saved = context.getSharedPreferences("noor_alarms", Context.MODE_PRIVATE)
                    .getString("lastFiredAdzanKey", "")
                saved == todayKey
            } catch (e: Exception) {
                false
            }
        }

        fun playAdzanAudioStatic(context: Context, muadzinId: String, prayerKey: String, useAlarmStream: Boolean) {
            stopAdzanPlayer()
            appContextRef = context.applicationContext
            try {
                val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Noor::AdzanDirectWakeLock").apply {
                    setReferenceCounted(false)
                    acquire(210_000L)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            try {
                val usage = if (useAlarmStream) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA
                val attrs = AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(usage)
                    .build()

                try {
                    val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                            .setAudioAttributes(attrs)
                            .setAcceptsDelayedFocusGain(false)
                            .build()
                        audioFocusRequest = req
                        am.requestAudioFocus(req)
                    } else {
                        @Suppress("DEPRECATION")
                        am.requestAudioFocus(
                            null,
                            if (useAlarmStream) AudioManager.STREAM_ALARM else AudioManager.STREAM_MUSIC,
                            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
                        )
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                val offlineFile = File(context.filesDir, "noor_offline/muadzin/$muadzinId.mp3")
                val player = MediaPlayer().apply {
                    setAudioAttributes(attrs)
                    if (offlineFile.exists() && offlineFile.length() > 10000) {
                        setDataSource(offlineFile.absolutePath)
                    } else {
                        val afd = context.resources.openRawResourceFd(R.raw.adzan_default)
                        setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                        afd.close()
                    }
                    setVolume(1.0f, 1.0f)
                    setOnCompletionListener {
                        stopAdzanPlayer()
                    }
                    setOnErrorListener { _, _, _ ->
                        stopAdzanPlayer()
                        true
                    }
                    prepare()
                    start()
                }
                activePlayer = player
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        fun postPreAdzanNotification(context: Context, prayerName: String, cityName: String, prayerTime: String, preMinutes: Int) {
            try {
                PrayerNotificationModule.ensureChannels(context)
                val openAppIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                } else {
                    PendingIntent.FLAG_UPDATE_CURRENT
                }
                val openAppPendingIntent = PendingIntent.getActivity(context, 1004, openAppIntent, pendingFlags)

                val title = "⏰ $preMinutes Menit Menuju Adzan $prayerName"
                val timeText = if (prayerTime.isNotEmpty()) " ($prayerTime WIB)" else ""
                val message = "Bersiap menunaikan sholat $prayerName$timeText untuk wilayah $cityName."

                val builder = NotificationCompat.Builder(context, PrayerNotificationModule.CHANNEL_ADZAN_BEEP_ID)
                    .setSmallIcon(R.drawable.ic_stat_noor)
                    .setContentTitle(title)
                    .setContentText(message)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setCategory(NotificationCompat.CATEGORY_REMINDER)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setColor(android.graphics.Color.parseColor("#0F3E36"))
                    .setAutoCancel(true)
                    .setContentIntent(openAppPendingIntent)

                NotificationManagerCompat.from(context).notify(PrayerNotificationModule.NOTIFICATION_PRE_ADZAN_ID, builder.build())
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        fun postAdzanAlertNotification(
            context: Context,
            prayerName: String,
            cityName: String,
            prayerTime: String,
            prayerMode: String,
            isPlayingFullAdzan: Boolean,
            isTest: Boolean
        ) {
            try {
                PrayerNotificationModule.ensureChannels(context)
                val openAppIntent = Intent(context, MainActivity::class.java).apply {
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
                val openAppPendingIntent = PendingIntent.getActivity(context, 1002, openAppIntent, pendingFlags)

                val stopIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                    action = PrayerAlarmReceiver.ACTION_STOP_ADZAN
                }
                val stopPendingIntent = PendingIntent.getBroadcast(context, 1003, stopIntent, pendingFlags)

                val prefix = if (isTest) "[Tes] " else ""
                val title = "${prefix}🕌 Waktu Sholat $prayerName Telah Tiba!"
                val timeText = if (prayerTime.isNotEmpty()) " ($prayerTime WIB)" else ""
                val message = "Allahu Akbar! Saatnya menunaikan ibadah sholat $prayerName$timeText untuk wilayah $cityName dan sekitarnya."

                val channelId = when (prayerMode) {
                    "silent" -> PrayerNotificationModule.CHANNEL_ADZAN_SILENT_ID
                    "beep" -> PrayerNotificationModule.CHANNEL_ADZAN_BEEP_ID
                    else -> PrayerNotificationModule.CHANNEL_ADZAN_ID
                }

                val builder = NotificationCompat.Builder(context, channelId)
                    .setSmallIcon(R.drawable.ic_stat_noor)
                    .setContentTitle(title)
                    .setContentText(message)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                    .setPriority(NotificationCompat.PRIORITY_MAX)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setColor(android.graphics.Color.parseColor("#0F3E36"))
                    .setColorized(true)
                    .setAutoCancel(true)
                    .setContentIntent(openAppPendingIntent)
                    .setFullScreenIntent(openAppPendingIntent, true)

                if (prayerMode == "beep") {
                    builder.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
                    builder.setDefaults(NotificationCompat.DEFAULT_VIBRATE or NotificationCompat.DEFAULT_LIGHTS)
                } else if (prayerMode == "adzan") {
                    builder.setDefaults(NotificationCompat.DEFAULT_VIBRATE or NotificationCompat.DEFAULT_LIGHTS)
                    builder.setVibrate(longArrayOf(0, 600, 300, 600))
                }

                if (isPlayingFullAdzan) {
                    builder.addAction(android.R.drawable.ic_media_pause, "Hentikan Adzan", stopPendingIntent)
                }
                builder.addAction(android.R.drawable.ic_menu_view, "Buka Aplikasi", openAppPendingIntent)

                NotificationManagerCompat.from(context).notify(PrayerNotificationModule.NOTIFICATION_ADZAN_ID, builder.build())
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
    private var lastBroadcastPollMs = 0L

    private val periodicRefresh = object : Runnable {
        override fun run() {
            try {
                val prefs = getSharedPreferences("noor_alarms", Context.MODE_PRIVATE)
                if (prefs.getBoolean("countdownEnabled", true)) {
                    val notif = buildCountdownNotification()
                    NotificationManagerCompat.from(this@PrayerForegroundService)
                        .notify(PrayerNotificationModule.NOTIFICATION_COUNTDOWN_ID, notif)

                    // Backup Watchdog: jika AlarmManager sempat ditunda OEM (Xiaomi/HyperOS/Samsung),
                    // ForegroundService langsung memicu adzan tepat waktu dengan deduplikasi harian.
                    checkAndTriggerMissedPrayerWatchdog(prefs)

                    val now = System.currentTimeMillis()
                    if (now - lastBroadcastPollMs >= BROADCAST_POLL_INTERVAL_MS) {
                        lastBroadcastPollMs = now
                        pollRemoteBroadcastsAsync()
                    }
                    handler.postDelayed(this, 30_000L)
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

            ACTION_SHOW_PRE_ADZAN -> {
                val prayerName = intent?.getStringExtra(PrayerAlarmReceiver.EXTRA_PRAYER_NAME) ?: "Sholat"
                val prayerTime = intent?.getStringExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TIME) ?: ""
                val cityName = intent?.getStringExtra(PrayerAlarmReceiver.EXTRA_CITY_NAME) ?: "Jakarta"
                val preMinutes = intent?.getIntExtra(PrayerAlarmReceiver.EXTRA_PRE_MINUTES, 10) ?: 10

                promoteForeground(buildCountdownNotification(), isPlayingMedia = activePlayer != null)
                showPreAdzanNotification(prayerName, cityName, prayerTime, preMinutes)
            }

            ACTION_PLAY_ADZAN -> {
                val prayerName = intent?.getStringExtra(PrayerAlarmReceiver.EXTRA_PRAYER_NAME) ?: "Sholat"
                val prayerKey = intent?.getStringExtra(PrayerAlarmReceiver.EXTRA_PRAYER_KEY) ?: "ashar"
                val prayerTime = intent?.getStringExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TIME) ?: ""
                val cityName = intent?.getStringExtra(PrayerAlarmReceiver.EXTRA_CITY_NAME) ?: "Jakarta"
                val muadzinId = intent?.getStringExtra(PrayerAlarmReceiver.EXTRA_MUADZIN_ID) ?: "mulla"
                val prayerMode = intent?.getStringExtra(PrayerAlarmReceiver.EXTRA_PRAYER_MODE) ?: "adzan"
                val isTest = intent?.getBooleanExtra(PrayerAlarmReceiver.EXTRA_IS_TEST, false) ?: false
                val notifAlreadyShown = intent?.getBooleanExtra("notif_already_shown", false) ?: false

                val prefs = getSharedPreferences("noor_alarms", Context.MODE_PRIVATE)
                val overrideSilent = prefs.getBoolean("overrideSilentMode", true)
                val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                val isPhoneNormal = audioManager.ringerMode == AudioManager.RINGER_MODE_NORMAL
                // Saat Tes Alarm, selalu bunyikan adzan agar pengguna dapat langsung memverifikasi audio
                val shouldPlayFullAdzan = isTest || ((prayerMode == "adzan") && (overrideSilent || isPhoneNormal))

                promoteForeground(buildCountdownNotification(), isPlayingMedia = shouldPlayFullAdzan)

                if (!notifAlreadyShown) {
                    postAdzanAlertNotification(
                        context = this,
                        prayerName = prayerName,
                        cityName = cityName,
                        prayerTime = prayerTime,
                        prayerMode = prayerMode,
                        isPlayingFullAdzan = shouldPlayFullAdzan,
                        isTest = isTest
                    )
                }

                if (shouldPlayFullAdzan) {
                    try {
                        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Noor::AdzanServiceWakeLock").apply {
                            setReferenceCounted(false)
                            acquire(210_000L)
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    playAdzanAudio(muadzinId, prayerKey, overrideSilent || isTest)
                }

                if (!isTest) {
                    markAdzanFiredToday(this, prayerKey)
                    PrayerNotificationModule.rescheduleSavedAlarms(this)
                }

                handler.removeCallbacks(periodicRefresh)
                handler.postDelayed(periodicRefresh, 30_000L)
            }

            else -> {
                val notif = buildCountdownNotification()
                promoteForeground(notif, isPlayingMedia = activePlayer != null)
                handler.removeCallbacks(periodicRefresh)
                handler.postDelayed(periodicRefresh, 5_000L)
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

    private fun playAdzanAudio(muadzinId: String, prayerKey: String, useAlarmStream: Boolean) {
        stopAdzanPlayer()
        appContextRef = applicationContext
        try {
            val targetMuadzin = muadzinId

            val usage = if (useAlarmStream) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA
            val attrs = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .setUsage(usage)
                .build()

            // Request AudioFocus resmi sebelum memutar adzan agar tidak terpotong audio lain
            try {
                val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                        .setAudioAttributes(attrs)
                        .setAcceptsDelayedFocusGain(false)
                        .build()
                    audioFocusRequest = req
                    am.requestAudioFocus(req)
                } else {
                    @Suppress("DEPRECATION")
                    am.requestAudioFocus(
                        null,
                        if (useAlarmStream) AudioManager.STREAM_ALARM else AudioManager.STREAM_MUSIC,
                        AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            val offlineFile = File(filesDir, "noor_offline/muadzin/$targetMuadzin.mp3")
            val player = MediaPlayer().apply {
                setAudioAttributes(attrs)
                if (offlineFile.exists() && offlineFile.length() > 10000) {
                    setDataSource(offlineFile.absolutePath)
                } else {
                    val afd = resources.openRawResourceFd(R.raw.adzan_default)
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                }
                setVolume(1.0f, 1.0f)
                setOnCompletionListener {
                    stopAdzanPlayer()
                    val prefs = getSharedPreferences("noor_alarms", Context.MODE_PRIVATE)
                    if (!prefs.getBoolean("countdownEnabled", true)) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    stopAdzanPlayer()
                    true
                }
                prepare()
                start()
            }
            activePlayer = player
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun showPreAdzanNotification(prayerName: String, cityName: String, prayerTime: String, preMinutes: Int) {
        try {
            val openAppIntent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val openAppPendingIntent = PendingIntent.getActivity(this, 1004, openAppIntent, pendingFlags)

            val title = "⏰ $preMinutes Menit Menuju Adzan $prayerName"
            val timeText = if (prayerTime.isNotEmpty()) " ($prayerTime WIB)" else ""
            val message = "Bersiap menunaikan sholat $prayerName$timeText untuk wilayah $cityName."

            val builder = NotificationCompat.Builder(this, PrayerNotificationModule.CHANNEL_ADZAN_BEEP_ID)
                .setSmallIcon(R.drawable.ic_stat_noor)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setColor(android.graphics.Color.parseColor("#0F3E36"))
                .setAutoCancel(true)
                .setContentIntent(openAppPendingIntent)

            NotificationManagerCompat.from(this).notify(PrayerNotificationModule.NOTIFICATION_PRE_ADZAN_ID, builder.build())
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun showAdzanAlertNotification(
        prayerName: String,
        cityName: String,
        prayerTime: String,
        prayerMode: String,
        isPlayingFullAdzan: Boolean,
        isTest: Boolean
    ) {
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

            val prefix = if (isTest) "[Tes] " else ""
            val title = "${prefix}🕌 Waktu Sholat $prayerName Telah Tiba!"
            val timeText = if (prayerTime.isNotEmpty()) " ($prayerTime WIB)" else ""
            val message = "Allahu Akbar! Saatnya menunaikan ibadah sholat $prayerName$timeText untuk wilayah $cityName dan sekitarnya."

            val channelId = when (prayerMode) {
                "silent" -> PrayerNotificationModule.CHANNEL_ADZAN_SILENT_ID
                "beep" -> PrayerNotificationModule.CHANNEL_ADZAN_BEEP_ID
                else -> PrayerNotificationModule.CHANNEL_ADZAN_ID
            }

            val builder = NotificationCompat.Builder(this, channelId)
                .setSmallIcon(R.drawable.ic_stat_noor)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setColor(android.graphics.Color.parseColor("#0F3E36"))
                .setColorized(true)
                .setAutoCancel(true)
                .setContentIntent(openAppPendingIntent)

            if (prayerMode == "beep") {
                builder.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
                builder.setDefaults(NotificationCompat.DEFAULT_VIBRATE or NotificationCompat.DEFAULT_LIGHTS)
            } else if (prayerMode == "adzan") {
                builder.setDefaults(NotificationCompat.DEFAULT_VIBRATE or NotificationCompat.DEFAULT_LIGHTS)
                builder.setVibrate(longArrayOf(0, 600, 300, 600))
            }

            if (isPlayingFullAdzan) {
                builder.addAction(android.R.drawable.ic_media_pause, "Hentikan Adzan", stopPendingIntent)
            }
            builder.addAction(android.R.drawable.ic_menu_view, "Buka Aplikasi", openAppPendingIntent)

            NotificationManagerCompat.from(this).notify(PrayerNotificationModule.NOTIFICATION_ADZAN_ID, builder.build())
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun pollRemoteBroadcastsAsync() {
        Thread {
            try {
                val prefs = getSharedPreferences("noor_alarms", Context.MODE_PRIVATE)
                val lastId = prefs.getLong("lastBroadcastId", 0L)
                val role = prefs.getString("userRole", "jamaah") ?: "jamaah"
                val city = prefs.getString("cityName", "Jakarta") ?: "Jakarta"
                val deviceId = prefs.getString("deviceId", "") ?: ""

                val endpointPath = "/notifications/pending"
                val query = "since_id=$lastId&role=${URLEncoder.encode(role, "UTF-8")}&city=${URLEncoder.encode(city, "UTF-8")}&device_id=${URLEncoder.encode(deviceId, "UTF-8")}"
                val targetUrl = "$API_BASE_URL$endpointPath?$query"

                var bodyText = executeSignedGet(targetUrl, endpointPath, MOBILE_APP_SECRET)
                if (bodyText == null) {
                    bodyText = executeSignedGet(targetUrl, endpointPath, BOOTSTRAP_FALLBACK_SECRET)
                }

                if (bodyText != null) {
                    val json = JSONObject(bodyText)
                    val list = json.optJSONArray("notifications")
                    var maxId = lastId

                    if (list != null) {
                        for (i in 0 until list.length()) {
                            val item = list.getJSONObject(i)
                            val id = item.optLong("id", 0L)
                            val title = item.optString("title", "Info Noor")
                            val message = item.optString("body", "")
                            val category = item.optString("category", "pengumuman")

                            if (id > lastId && message.isNotEmpty()) {
                                showBroadcastNotification(id.toInt(), title, message, category)
                                if (id > maxId) maxId = id
                            }
                        }
                    }

                    if (maxId > lastId) {
                        prefs.edit().putLong("lastBroadcastId", maxId).apply()
                    }
                }
            } catch (e: Exception) {
                // Silent ignore when offline
            }
        }.start()
    }

    private fun executeSignedGet(targetUrl: String, endpointPath: String, secret: String): String? {
        return try {
            val timestamp = (System.currentTimeMillis() / 1000L).toString()
            val nonce = UUID.randomUUID().toString().replace("-", "").take(16)
            val canonical = "$MOBILE_APP_ID|android|$timestamp|$nonce|GET|$endpointPath"
            val signature = hmacSha256(canonical, secret)

            val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "Noor-Mobile-Native/1.1.1 (Android)")
                setRequestProperty("X-Noor-Client", "noor-mobile-native")
                setRequestProperty("X-Noor-Platform", "android")
                setRequestProperty("X-Noor-App-Id", MOBILE_APP_ID)
                setRequestProperty("X-Noor-Timestamp", timestamp)
                setRequestProperty("X-Noor-Nonce", nonce)
                setRequestProperty("X-Noor-Signature", signature)
            }

            val code = conn.responseCode
            val result = if (code == 200) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
            conn.disconnect()
            result
        } catch (e: Exception) {
            null
        }
    }

    private fun hmacSha256(data: String, secret: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        val keySpec = SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256")
        mac.init(keySpec)
        return mac.doFinal(data.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }

    private fun showBroadcastNotification(notifId: Int, title: String, message: String, category: String) {
        try {
            val openAppIntent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val openAppPendingIntent = PendingIntent.getActivity(this, 4000 + (notifId % 500), openAppIntent, pendingFlags)

            val iconPrefix = when (category) {
                "kajian" -> "🕌 "
                "pengumuman" -> "📢 "
                else -> "✨ "
            }

            val builder = NotificationCompat.Builder(this, PrayerNotificationModule.CHANNEL_BROADCAST_ID)
                .setSmallIcon(R.drawable.ic_stat_noor)
                .setContentTitle("$iconPrefix$title")
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setColor(android.graphics.Color.parseColor("#0F3E36"))
                .setAutoCancel(true)
                .setContentIntent(openAppPendingIntent)

            NotificationManagerCompat.from(this).notify(4000 + (notifId % 500), builder.build())
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun checkAndTriggerMissedPrayerWatchdog(prefs: android.content.SharedPreferences) {
        try {
            if (!prefs.getBoolean("enabled", true)) return
            val nowCal = Calendar.getInstance()
            val currentMinutes = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
            val isFriday = nowCal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
            val cityName = prefs.getString("cityName", "Jakarta") ?: "Jakarta"
            val defaultMuadzin = prefs.getString("muadzinId", "mulla") ?: "mulla"
            val overrideSilent = prefs.getBoolean("overrideSilentMode", true)
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val isPhoneNormal = audioManager.ringerMode == AudioManager.RINGER_MODE_NORMAL

            val prayers = listOf(
                Pair("subuh", "Subuh"),
                Pair("dzuhur", if (isFriday) "Jum'at" else "Dzuhur"),
                Pair("ashar", "Ashar"),
                Pair("maghrib", "Maghrib"),
                Pair("isya", "Isya")
            )

            for ((key, label) in prayers) {
                val mode = prefs.getString("mode_$key", "adzan") ?: "adzan"
                if (mode == "off") continue
                val timeStr = prefs.getString("timing_$key", null) ?: continue
                val targetMins = parseMinutes(timeStr)
                val diff = currentMinutes - targetMins
                if (diff in 0..1 && !wasAdzanFiredToday(this, key)) {
                    markAdzanFiredToday(this, key)
                    val muadzinId = prefs.getString("muadzin_$key", null) ?: defaultMuadzin
                    val shouldPlay = (mode == "adzan") && (overrideSilent || isPhoneNormal)
                    promoteForeground(buildCountdownNotification(), isPlayingMedia = shouldPlay)
                    postAdzanAlertNotification(
                        context = this,
                        prayerName = label,
                        cityName = cityName,
                        prayerTime = timeStr,
                        prayerMode = mode,
                        isPlayingFullAdzan = shouldPlay,
                        isTest = false
                    )
                    if (shouldPlay) {
                        playAdzanAudio(muadzinId, key, overrideSilent)
                    }
                    PrayerNotificationModule.rescheduleSavedAlarms(this)
                    break
                }
            }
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
            .setSmallIcon(R.drawable.ic_stat_noor)
            .setColor(android.graphics.Color.parseColor("#0F3E36"))
            .setColorized(true)
            .setContentTitle(title)
            .setContentText(message)
            .setCustomContentView(collapsedView)
            .setCustomBigContentView(expandedView)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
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
