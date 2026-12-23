package com.noor.islamicapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build

class PrayerAlarmReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_ALARM_PRAYER = "com.noor.islamicapp.ALARM_PRAYER"
        const val ACTION_PRE_ADZAN = "com.noor.islamicapp.PRE_ADZAN"
        const val ACTION_STOP_ADZAN = "com.noor.islamicapp.STOP_ADZAN"
        const val ACTION_RESTART_SERVICE = "com.noor.islamicapp.RESTART_SERVICE"
        const val EXTRA_PRAYER_NAME = "prayer_name"
        const val EXTRA_PRAYER_KEY = "prayer_key"
        const val EXTRA_PRAYER_TIME = "prayer_time"
        const val EXTRA_CITY_NAME = "city_name"
        const val EXTRA_MUADZIN_ID = "muadzin_id"
        const val EXTRA_PRAYER_MODE = "prayer_mode"
        const val EXTRA_PRE_MINUTES = "pre_minutes"
        const val EXTRA_IS_TEST = "is_test"

        fun stopAdzan() {
            PrayerForegroundService.stopAdzanPlayer()
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        PrayerNotificationModule.ensureChannels(context)

        when (action) {
            ACTION_STOP_ADZAN -> {
                PrayerForegroundService.stopAdzanPlayer()
                try {
                    androidx.core.app.NotificationManagerCompat.from(context)
                        .cancel(PrayerNotificationModule.NOTIFICATION_ADZAN_ID)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                try {
                    val stopSvc = Intent(context, PrayerForegroundService::class.java).apply {
                        this.action = PrayerForegroundService.ACTION_STOP_ADZAN
                    }
                    context.startService(stopSvc)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                return
            }

            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.QUICKBOOT_POWERON",
            Intent.ACTION_MY_PACKAGE_REPLACED,
            ACTION_RESTART_SERVICE -> {
                PrayerNotificationModule.rescheduleSavedAlarms(context)
                PrayerForegroundService.startOrUpdate(context)
                return
            }

            ACTION_PRE_ADZAN -> {
                val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "Sholat"
                val prayerTime = intent.getStringExtra(EXTRA_PRAYER_TIME) ?: ""
                val cityName = intent.getStringExtra(EXTRA_CITY_NAME) ?: "Jakarta"
                val preMinutes = intent.getIntExtra(EXTRA_PRE_MINUTES, 10)

                // Tampilkan langsung dari Receiver agar anti-blokir FGS Android 14+
                PrayerForegroundService.postPreAdzanNotification(context, prayerName, cityName, prayerTime, preMinutes)
                return
            }

            ACTION_ALARM_PRAYER -> {
                val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "Sholat"
                val prayerKey = intent.getStringExtra(EXTRA_PRAYER_KEY) ?: "ashar"
                val prayerTime = intent.getStringExtra(EXTRA_PRAYER_TIME) ?: ""
                val cityName = intent.getStringExtra(EXTRA_CITY_NAME) ?: "Jakarta"
                val muadzinId = intent.getStringExtra(EXTRA_MUADZIN_ID) ?: "mulla"
                val prayerMode = intent.getStringExtra(EXTRA_PRAYER_MODE) ?: "adzan"
                val isTest = intent.getBooleanExtra(EXTRA_IS_TEST, false)

                val prefs = context.getSharedPreferences("noor_alarms", Context.MODE_PRIVATE)
                val overrideSilent = prefs.getBoolean("overrideSilentMode", true)
                val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                val isPhoneNormal = audioManager.ringerMode == AudioManager.RINGER_MODE_NORMAL
                val shouldPlayFullAdzan = isTest || ((prayerMode == "adzan") && (overrideSilent || isPhoneNormal))

                // 1. WAJIB tampilkan notifikasi heads-up Adzan LANGSUNG di Receiver
                // agar 100% muncul bahkan jika Android 14/15/HyperOS memblokir startForegroundService()
                PrayerForegroundService.postAdzanAlertNotification(
                    context = context,
                    prayerName = prayerName,
                    cityName = cityName,
                    prayerTime = prayerTime,
                    prayerMode = prayerMode,
                    isPlayingFullAdzan = shouldPlayFullAdzan,
                    isTest = isTest
                )

                // 2. Jadwalkan ulang alarm untuk besok jika bukan tes
                if (!isTest) {
                    PrayerForegroundService.markAdzanFiredToday(context, prayerKey)
                    PrayerNotificationModule.rescheduleSavedAlarms(context)
                }

                // 3. Jalankan ForegroundService untuk pemutaran audio persisten;
                // jika Android memblokir FGS dari background, fallback langsung putar audio adzan!
                val serviceIntent = Intent(context, PrayerForegroundService::class.java).apply {
                    this.action = PrayerForegroundService.ACTION_PLAY_ADZAN
                    putExtra(EXTRA_PRAYER_NAME, prayerName)
                    putExtra(EXTRA_PRAYER_KEY, prayerKey)
                    putExtra(EXTRA_PRAYER_TIME, prayerTime)
                    putExtra(EXTRA_CITY_NAME, cityName)
                    putExtra(EXTRA_MUADZIN_ID, muadzinId)
                    putExtra(EXTRA_PRAYER_MODE, prayerMode)
                    putExtra(EXTRA_IS_TEST, isTest)
                    putExtra("notif_already_shown", true)
                }

                val startedService = startForegroundSafe(context, serviceIntent)
                if (!startedService && shouldPlayFullAdzan) {
                    PrayerForegroundService.playAdzanAudioStatic(
                        context = context.applicationContext,
                        muadzinId = muadzinId,
                        prayerKey = prayerKey,
                        useAlarmStream = overrideSilent || isTest
                    )
                }
            }
        }
    }

    private fun startForegroundSafe(context: Context, intent: Intent): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
