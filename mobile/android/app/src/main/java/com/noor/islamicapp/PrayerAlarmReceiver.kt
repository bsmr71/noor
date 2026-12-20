package com.noor.islamicapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class PrayerAlarmReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_ALARM_PRAYER = "com.noor.islamicapp.ALARM_PRAYER"
        const val ACTION_STOP_ADZAN = "com.noor.islamicapp.STOP_ADZAN"
        const val ACTION_RESTART_SERVICE = "com.noor.islamicapp.RESTART_SERVICE"
        const val EXTRA_PRAYER_NAME = "prayer_name"
        const val EXTRA_PRAYER_KEY = "prayer_key"
        const val EXTRA_PRAYER_TIME = "prayer_time"
        const val EXTRA_CITY_NAME = "city_name"
        const val EXTRA_MUADZIN_ID = "muadzin_id"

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

            ACTION_ALARM_PRAYER -> {
                val serviceIntent = Intent(context, PrayerForegroundService::class.java).apply {
                    this.action = PrayerForegroundService.ACTION_PLAY_ADZAN
                    putExtra(EXTRA_PRAYER_NAME, intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "Sholat")
                    putExtra(EXTRA_PRAYER_KEY, intent.getStringExtra(EXTRA_PRAYER_KEY) ?: "ashar")
                    putExtra(EXTRA_PRAYER_TIME, intent.getStringExtra(EXTRA_PRAYER_TIME) ?: "")
                    putExtra(EXTRA_CITY_NAME, intent.getStringExtra(EXTRA_CITY_NAME) ?: "Jakarta")
                    putExtra(EXTRA_MUADZIN_ID, intent.getStringExtra(EXTRA_MUADZIN_ID) ?: "mulla")
                }

                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(serviceIntent)
                    } else {
                        context.startService(serviceIntent)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }
}
