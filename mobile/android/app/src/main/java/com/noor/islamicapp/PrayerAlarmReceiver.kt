package com.noor.islamicapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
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

        when (action) {
            ACTION_STOP_ADZAN -> {
                PrayerForegroundService.stopAdzanPlayer()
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
                val serviceIntent = Intent(context, PrayerForegroundService::class.java).apply {
                    this.action = PrayerForegroundService.ACTION_SHOW_PRE_ADZAN
                    putExtra(EXTRA_PRAYER_NAME, intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "Sholat")
                    putExtra(EXTRA_PRAYER_TIME, intent.getStringExtra(EXTRA_PRAYER_TIME) ?: "")
                    putExtra(EXTRA_CITY_NAME, intent.getStringExtra(EXTRA_CITY_NAME) ?: "Jakarta")
                    putExtra(EXTRA_PRE_MINUTES, intent.getIntExtra(EXTRA_PRE_MINUTES, 10))
                }
                startForegroundSafe(context, serviceIntent)
                return
            }

            ACTION_ALARM_PRAYER -> {
                val serviceIntent = Intent(context, PrayerForegroundService::class.java).apply {
                    this.action = PrayerForegroundService.ACTION_PLAY_ADZAN
                    putExtra(EXTRA_PRAYER_NAME, intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "Sholat")
                    putExtra(EXTRA_PRAYER_KEY, intent.getStringExtra(EXTRA_PRAYER_KEY) ?: "ashar")
                    putExtra(EXTRA_PRAYER_TIME, intent.getStringExtra(EXTRA_PRAYER_TIME) ?: "")
                    putExtra(EXTRA_CITY_NAME, intent.getStringExtra(EXTRA_CITY_NAME) ?: "Jakarta")
                    putExtra(EXTRA_MUADZIN_ID, intent.getStringExtra(EXTRA_MUADZIN_ID) ?: "mulla")
                    putExtra(EXTRA_PRAYER_MODE, intent.getStringExtra(EXTRA_PRAYER_MODE) ?: "adzan")
                    putExtra(EXTRA_IS_TEST, intent.getBooleanExtra(EXTRA_IS_TEST, false))
                }
                startForegroundSafe(context, serviceIntent)
            }
        }
    }

    private fun startForegroundSafe(context: Context, intent: Intent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
