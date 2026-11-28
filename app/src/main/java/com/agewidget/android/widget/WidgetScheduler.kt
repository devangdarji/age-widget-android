package com.agewidget.android.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import com.agewidget.android.core.AgeCalculator
import com.agewidget.android.model.ConfigStore
import java.time.LocalDateTime

object WidgetScheduler {

    private const val REQUEST_CODE_AGE_ALARM = 1001

    fun scheduleNextAgeUpdate(context: Context) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val widgetIds = appWidgetManager.getAppWidgetIds(
            ComponentName(context, AgeWidgetProvider::class.java)
        )
        if (widgetIds.isEmpty()) {
            cancelAgeUpdates(context)
            return
        }

        val config = ConfigStore.loadAgeConfig(context)
        val delayMs = AgeCalculator.getMillisUntilNextUpdate(
            now = LocalDateTime.now(),
            cadence = config.updateMode,
            birthHour = config.birthHour
        )
        val triggerAtMillis = System.currentTimeMillis() + delayMs

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildAlarmPendingIntent(context)

        val canUseExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canUseExact) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun cancelAgeUpdates(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildAlarmPendingIntent(context))
    }

    private fun buildAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, AgeWidgetProvider::class.java).apply {
            action = AgeWidgetProvider.ACTION_AUTO_UPDATE
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_AGE_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
