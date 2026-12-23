package com.noor.islamicapp

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod
import com.facebook.react.bridge.ReadableMap
import com.google.firebase.messaging.FirebaseMessaging
import java.util.Calendar

class PrayerNotificationModule(private val reactContext: ReactApplicationContext) :
    ReactContextBaseJavaModule(reactContext) {

    companion object {
        const val CHANNEL_COUNTDOWN_ID = "noor_prayer_countdown_v2"
        const val CHANNEL_ADZAN_ID = "noor_adzan_alerts_v2"
        const val CHANNEL_ADZAN_BEEP_ID = "noor_adzan_beep_v2"
        const val CHANNEL_ADZAN_SILENT_ID = "noor_adzan_silent"
        const val CHANNEL_BROADCAST_ID = "noor_broadcast_alerts"
        const val NOTIFICATION_COUNTDOWN_ID = 1001
        const val NOTIFICATION_ADZAN_ID = 1002
        const val NOTIFICATION_PRE_ADZAN_ID = 1004

        fun ensureChannels(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val notificationManager =
                    context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

                // Clean up legacy channels
                try {
                    notificationManager.deleteNotificationChannel("noor_prayer_countdown")
                    notificationManager.deleteNotificationChannel("noor_adzan_alerts")
                } catch (e: Exception) {}

                // IMPORTANCE_DEFAULT + silent sound so the icon ALWAYS appears in the status bar without making noise
                val countdownChannel = NotificationChannel(
                    CHANNEL_COUNTDOWN_ID,
                    "Hitung Mundur Waktu Sholat",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Menampilkan ikon & hitung mundur waktu sholat di status bar"
                    setShowBadge(false)
                    enableVibration(false)
                    setSound(null, null)
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                }

                // Channel Adzan Penuh: IMPORTANCE_HIGH tanpa suara sistem (suara adzan diputar penuh oleh MediaPlayer)
                val adzanChannel = NotificationChannel(
                    CHANNEL_ADZAN_ID,
                    "Panggilan Adzan Penuh",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Notifikasi heads-up saat adzan penuh berkumandang"
                    setShowBadge(true)
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 600, 300, 600)
                    setSound(null, null)
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                }

                // Channel Beep & Pra-Adzan: IMPORTANCE_HIGH dengan bunyi notifikasi sistem
                val adzanBeepChannel = NotificationChannel(
                    CHANNEL_ADZAN_BEEP_ID,
                    "Pengingat Sholat & Pra-Adzan",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Notifikasi bunyi singkat saat mode Beep atau pengingat pra-adzan"
                    setShowBadge(true)
                    enableVibration(true)
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                }

                val adzanSilentChannel = NotificationChannel(
                    CHANNEL_ADZAN_SILENT_ID,
                    "Panggilan Sholat (Mode Senyap)",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Banner notifikasi waktu sholat tanpa suara"
                    setShowBadge(true)
                    enableVibration(false)
                    setSound(null, null)
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                }

                val broadcastChannel = NotificationChannel(
                    CHANNEL_BROADCAST_ID,
                    "Pengumuman & Info Kajian",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Siaran pengumuman resmi dan jadwal kajian dari Noor Console"
                    setShowBadge(true)
                    enableVibration(true)
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                }

                notificationManager.createNotificationChannel(countdownChannel)
                notificationManager.createNotificationChannel(adzanChannel)
                notificationManager.createNotificationChannel(adzanBeepChannel)
                notificationManager.createNotificationChannel(adzanSilentChannel)
                notificationManager.createNotificationChannel(broadcastChannel)
            }
        }

        private fun scheduleSingleAlarm(
            alarmManager: AlarmManager,
            triggerMillis: Long,
            showAppPendingIntent: PendingIntent,
            broadcastPendingIntent: PendingIntent
        ) {
            val canUseExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }

            if (canUseExact) {
                try {
                    val info = AlarmManager.AlarmClockInfo(triggerMillis, showAppPendingIntent)
                    alarmManager.setAlarmClock(info, broadcastPendingIntent)
                    return
                } catch (se: SecurityException) {
                    // Fallback below
                }
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, broadcastPendingIntent)
                        return
                    }
                } catch (se: SecurityException) {
                    // Fallback below
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, broadcastPendingIntent)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerMillis, broadcastPendingIntent)
            }
        }

        fun rescheduleSavedAlarms(context: Context) {
            try {
                cancelAllAlarms(context)
                val prefs = context.getSharedPreferences("noor_alarms", Context.MODE_PRIVATE)
                val isEnabled = prefs.getBoolean("enabled", true)
                if (!isEnabled) return

                val cityName = prefs.getString("cityName", "Jakarta") ?: "Jakarta"
                val muadzinId = prefs.getString("muadzinId", "mulla") ?: "mulla"
                val preAdzanMinutes = prefs.getInt("preAdzanMinutes", 0)
                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

                val prayerList = listOf(
                    Triple("subuh", "Subuh", 2001),
                    Triple("dzuhur", "Dzuhur", 2002),
                    Triple("ashar", "Ashar", 2003),
                    Triple("maghrib", "Maghrib", 2004),
                    Triple("isya", "Isya", 2005)
                )

                val now = System.currentTimeMillis()
                val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                } else {
                    PendingIntent.FLAG_UPDATE_CURRENT
                }

                val showAppIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val showAppPendingIntent = PendingIntent.getActivity(context, 0, showAppIntent, pendingFlags)

                for ((key, label, requestCode) in prayerList) {
                    val mode = prefs.getString("mode_$key", "adzan") ?: "adzan"
                    if (mode == "off") continue

                    val prayerMuadzinId = prefs.getString("muadzin_$key", null) ?: muadzinId

                    val timeStr = prefs.getString("timing_$key", null) ?: continue
                    val parts = timeStr.split(":")
                    if (parts.size < 2) continue
                    val hour = parts[0].toIntOrNull() ?: continue
                    val min = parts[1].toIntOrNull() ?: continue

                    val cal = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, hour)
                        set(Calendar.MINUTE, min)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }

                    if (cal.timeInMillis <= now) {
                        cal.add(Calendar.DAY_OF_YEAR, 1)
                    }

                    val isFridayDzuhur = (key == "dzuhur" && cal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY)
                    val displayLabel = if (isFridayDzuhur) "Jum'at" else label

                    // 1. Main Adzan Alarm
                    val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                        action = PrayerAlarmReceiver.ACTION_ALARM_PRAYER
                        putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_NAME, displayLabel)
                        putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_KEY, key)
                        putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TIME, timeStr)
                        putExtra(PrayerAlarmReceiver.EXTRA_CITY_NAME, cityName)
                        putExtra(PrayerAlarmReceiver.EXTRA_MUADZIN_ID, prayerMuadzinId)
                        putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_MODE, mode)
                    }
                    val pendingIntent = PendingIntent.getBroadcast(context, requestCode, intent, pendingFlags)
                    scheduleSingleAlarm(alarmManager, cal.timeInMillis, showAppPendingIntent, pendingIntent)

                    // 2. Pre-Adzan Reminder Alarm (5 / 10 / 15 min before)
                    if (preAdzanMinutes > 0) {
                        val preTrigger = cal.timeInMillis - (preAdzanMinutes * 60_000L)
                        if (preTrigger > now) {
                            val preIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                                action = PrayerAlarmReceiver.ACTION_PRE_ADZAN
                                putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_NAME, displayLabel)
                                putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TIME, timeStr)
                                putExtra(PrayerAlarmReceiver.EXTRA_CITY_NAME, cityName)
                                putExtra(PrayerAlarmReceiver.EXTRA_PRE_MINUTES, preAdzanMinutes)
                            }
                            val prePending = PendingIntent.getBroadcast(context, requestCode + 100, preIntent, pendingFlags)
                            scheduleSingleAlarm(alarmManager, preTrigger, showAppPendingIntent, prePending)
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        fun cancelAllAlarms(context: Context) {
            try {
                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                val requestCodes = listOf(2001, 2002, 2003, 2004, 2005, 2101, 2102, 2103, 2104, 2105)
                val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                } else {
                    PendingIntent.FLAG_UPDATE_CURRENT
                }
                for (code in requestCodes) {
                    val actionStr = if (code >= 2100) PrayerAlarmReceiver.ACTION_PRE_ADZAN else PrayerAlarmReceiver.ACTION_ALARM_PRAYER
                    val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                        action = actionStr
                    }
                    val pendingIntent = PendingIntent.getBroadcast(context, code, intent, pendingFlags)
                    alarmManager.cancel(pendingIntent)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    init {
        ensureChannels(reactContext)
    }

    override fun getName(): String = "PrayerNotification"

    @ReactMethod
    fun getFcmToken(promise: Promise) {
        try {
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (task.isSuccessful && !task.result.isNullOrEmpty()) {
                    val token = task.result
                    reactContext.applicationContext
                        .getSharedPreferences("noor_alarms", Context.MODE_PRIVATE)
                        .edit()
                        .putString("fcmToken", token)
                        .apply()
                    promise.resolve(token)
                } else {
                    val cached = reactContext.applicationContext
                        .getSharedPreferences("noor_alarms", Context.MODE_PRIVATE)
                        .getString("fcmToken", null)
                    promise.resolve(cached)
                }
            }
        } catch (e: Exception) {
            promise.resolve(null)
        }
    }

    @ReactMethod
    fun configureNotificationPreferences(config: ReadableMap) {
        try {
            val context = reactContext.applicationContext
            val prefs = context.getSharedPreferences("noor_alarms", Context.MODE_PRIVATE)
            val editor = prefs.edit()

            if (config.hasKey("preAdzanMinutes")) {
                editor.putInt("preAdzanMinutes", config.getInt("preAdzanMinutes"))
            }
            if (config.hasKey("overrideSilentMode")) {
                editor.putBoolean("overrideSilentMode", config.getBoolean("overrideSilentMode"))
            }
            if (config.hasKey("userRole")) {
                editor.putString("userRole", config.getString("userRole") ?: "jamaah")
            }
            if (config.hasKey("deviceId")) {
                editor.putString("deviceId", config.getString("deviceId") ?: "")
            }
            if (config.hasKey("modes") && !config.isNull("modes")) {
                val modesMap = config.getMap("modes")
                val keys = listOf("subuh", "dzuhur", "ashar", "maghrib", "isya")
                for (k in keys) {
                    if (modesMap != null && modesMap.hasKey(k)) {
                        editor.putString("mode_$k", modesMap.getString(k) ?: "adzan")
                    }
                }
            }
            if (config.hasKey("prayerMuadzins") && !config.isNull("prayerMuadzins")) {
                val muadzinsMap = config.getMap("prayerMuadzins")
                val keys = listOf("subuh", "dzuhur", "ashar", "maghrib", "isya")
                for (k in keys) {
                    if (muadzinsMap != null && muadzinsMap.hasKey(k)) {
                        val mId = muadzinsMap.getString(k)
                        if (!mId.isNullOrEmpty()) {
                            editor.putString("muadzin_$k", mId)
                        }
                    }
                }
            }
            editor.commit()
            rescheduleSavedAlarms(context)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    @ReactMethod
    fun scheduleTestAlarm(delaySeconds: Int, muadzinId: String?, cityName: String?) {
        try {
            val context = reactContext.applicationContext
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val showAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val showAppPendingIntent = PendingIntent.getActivity(context, 0, showAppIntent, pendingFlags)

            val triggerAt = System.currentTimeMillis() + (delaySeconds.coerceIn(3, 60) * 1000L)
            val testIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                action = PrayerAlarmReceiver.ACTION_ALARM_PRAYER
                putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_NAME, "Adzan")
                putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_KEY, "ashar")
                putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TIME, "Uji Coba")
                putExtra(PrayerAlarmReceiver.EXTRA_CITY_NAME, cityName ?: "Jakarta")
                putExtra(PrayerAlarmReceiver.EXTRA_MUADZIN_ID, muadzinId ?: "mulla")
                putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_MODE, "adzan")
                putExtra(PrayerAlarmReceiver.EXTRA_IS_TEST, true)
            }
            val testPending = PendingIntent.getBroadcast(context, 2999, testIntent, pendingFlags)
            scheduleSingleAlarm(alarmManager, triggerAt, showAppPendingIntent, testPending)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    @ReactMethod
    fun getNotificationHealth(promise: Promise) {
        try {
            val context = reactContext.applicationContext
            val notifEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val exactAllowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }

            val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            val ignoringBattery = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                powerManager.isIgnoringBatteryOptimizations(context.packageName)
            } else {
                true
            }

            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val ringer = when (audioManager.ringerMode) {
                AudioManager.RINGER_MODE_SILENT -> "silent"
                AudioManager.RINGER_MODE_VIBRATE -> "vibrate"
                else -> "normal"
            }

            val result = Arguments.createMap().apply {
                putBoolean("notificationsEnabled", notifEnabled)
                putBoolean("exactAlarmsAllowed", exactAllowed)
                putBoolean("ignoringBatteryOptimizations", ignoringBattery)
                putString("ringerMode", ringer)
                putString("manufacturer", Build.MANUFACTURER ?: "Android")
            }
            promise.resolve(result)
        } catch (e: Exception) {
            promise.reject("HEALTH_CHECK_ERROR", e.message, e)
        }
    }

    @ReactMethod
    fun openBatteryOptimizationSettings() {
        try {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:${reactContext.packageName}")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
            } else {
                Intent(Settings.ACTION_SETTINGS).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
            }
            reactContext.startActivity(intent)
        } catch (e: Exception) {
            try {
                val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                reactContext.startActivity(fallback)
            } catch (ex: Exception) {
                openAppDetailsSettings()
            }
        }
    }

    @ReactMethod
    fun openExactAlarmSettings() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:${reactContext.packageName}")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                reactContext.startActivity(intent)
                return
            }
        } catch (e: Exception) {
            // Fallback
        }
        openAppDetailsSettings()
    }

    @ReactMethod
    fun openNotificationSettings() {
        try {
            val intent = Intent().apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    action = Settings.ACTION_APP_NOTIFICATION_SETTINGS
                    putExtra(Settings.EXTRA_APP_PACKAGE, reactContext.packageName)
                } else {
                    action = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                    data = Uri.parse("package:${reactContext.packageName}")
                }
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            reactContext.startActivity(intent)
        } catch (e: Exception) {
            openAppDetailsSettings()
        }
    }

    @ReactMethod
    fun openAutoStartSettings() {
        val oemIntents = listOf(
            Intent().setComponent(ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")),
            Intent().setComponent(ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity")),
            Intent().setComponent(ComponentName("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity")),
            Intent().setComponent(ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity")),
            Intent().setComponent(ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity")),
            Intent().setComponent(ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"))
        )
        for (candidate in oemIntents) {
            try {
                candidate.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                if (reactContext.packageManager.resolveActivity(candidate, 0) != null) {
                    reactContext.startActivity(candidate)
                    return
                }
            } catch (e: Exception) {
                // Try next OEM intent
            }
        }
        openAppDetailsSettings()
    }

    private fun openAppDetailsSettings() {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${reactContext.packageName}")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            reactContext.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    @ReactMethod
    fun schedulePrayerTimes(timings: ReadableMap, cityName: String, muadzinId: String, isEnabled: Boolean) {
        try {
            val context = reactContext.applicationContext
            val prefs = context.getSharedPreferences("noor_alarms", Context.MODE_PRIVATE)
            val editor = prefs.edit()
            editor.putBoolean("enabled", isEnabled)
            editor.putString("cityName", cityName)
            editor.putString("muadzinId", muadzinId)

            val keys = listOf("subuh", "dzuhur", "ashar", "maghrib", "isya")
            for (k in keys) {
                if (timings.hasKey(k)) {
                    editor.putString("timing_$k", timings.getString(k))
                }
            }
            editor.commit()

            if (!isEnabled) {
                cancelAllAlarms(context)
            } else {
                rescheduleSavedAlarms(context)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    @ReactMethod
    fun stopAdzanAudio() {
        PrayerAlarmReceiver.stopAdzan()
    }

    @ReactMethod
    fun showCountdown(
        title: String,
        message: String,
        isOngoing: Boolean,
        targetTimestampMillis: Double,
        progressPercent: Int,
        prayerName: String?,
        prayerTime: String?,
        cityName: String?,
        timings: ReadableMap?
    ) {
        try {
            val context = reactContext.applicationContext
            val prefs = context.getSharedPreferences("noor_alarms", Context.MODE_PRIVATE)
            val editor = prefs.edit()
            editor.putBoolean("countdownEnabled", true)
            if (!cityName.isNullOrEmpty()) {
                editor.putString("cityName", cityName)
            }
            if (timings != null) {
                val keys = listOf("subuh", "dzuhur", "ashar", "maghrib", "isya")
                for (k in keys) {
                    if (timings.hasKey(k)) {
                        editor.putString("timing_$k", timings.getString(k))
                    }
                }
            }
            editor.apply()

            PrayerForegroundService.startOrUpdate(context)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    @ReactMethod
    fun showAdzanAlert(prayerName: String, cityName: String, prayerTime: String) {
        try {
            ensureChannels(reactContext)

            val openAppIntent = Intent(reactContext, MainActivity::class.java).apply {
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
            val openAppPendingIntent = PendingIntent.getActivity(reactContext, 1002, openAppIntent, pendingFlags)

            val stopIntent = Intent(reactContext, PrayerAlarmReceiver::class.java).apply {
                action = PrayerAlarmReceiver.ACTION_STOP_ADZAN
            }
            val stopPendingIntent = PendingIntent.getBroadcast(reactContext, 1003, stopIntent, pendingFlags)

            val title = "🕌 Waktu Sholat $prayerName Telah Tiba!"
            val timeText = if (prayerTime.isNotEmpty()) " ($prayerTime WIB)" else ""
            val message = "Allahu Akbar! Saatnya menunaikan ibadah sholat $prayerName$timeText untuk wilayah $cityName dan sekitarnya."

            val builder = NotificationCompat.Builder(reactContext, CHANNEL_ADZAN_ID)
                .setSmallIcon(R.drawable.ic_stat_noor)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setDefaults(NotificationCompat.DEFAULT_VIBRATE or NotificationCompat.DEFAULT_LIGHTS)
                .setVibrate(longArrayOf(0, 600, 300, 600))
                .setColor(android.graphics.Color.parseColor("#0F3E36"))
                .setColorized(true)
                .setAutoCancel(true)
                .setContentIntent(openAppPendingIntent)
                .addAction(android.R.drawable.ic_media_pause, "Hentikan Adzan", stopPendingIntent)
                .addAction(android.R.drawable.ic_menu_view, "Buka Aplikasi", openAppPendingIntent)

            NotificationManagerCompat.from(reactContext).notify(NOTIFICATION_ADZAN_ID, builder.build())
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    @ReactMethod
    fun cancelCountdown() {
        try {
            val context = reactContext.applicationContext
            context.getSharedPreferences("noor_alarms", Context.MODE_PRIVATE)
                .edit()
                .putBoolean("countdownEnabled", false)
                .apply()
            PrayerForegroundService.stopCountdownService(context)
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_COUNTDOWN_ID)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
