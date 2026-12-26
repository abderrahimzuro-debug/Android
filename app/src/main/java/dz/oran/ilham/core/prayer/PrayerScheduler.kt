package dz.oran.ilham.core.prayer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import dz.oran.ilham.core.settings.SettingsRepository
import kotlinx.coroutines.flow.first

class PrayerScheduler(
    private val context: Context,
    private val settings: SettingsRepository,
    private val prayer: PrayerRepository,
) {
    private val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun exactAvailable(): Boolean = Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()

    suspend fun scheduleNext() {
        val state = settings.settings.first()
        if (!state.adhanEnabled) {
            cancel()
            return
        }
        val next = runCatching { prayer.next(state) }.getOrNull() ?: return
        val intent = Intent(context, AdhanReceiver::class.java).setAction(AdhanReceiver.ACTION_ADHAN)
        val pending = PendingIntent.getBroadcast(
            context, 1001, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (exactAvailable()) {
            try {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.timeMillis, pending)
            } catch (_: SecurityException) {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.timeMillis, pending)
                Log.i("IlhamAdhan", "Inexact fallback scheduled for ${next.kind}")
            }
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.timeMillis, pending)
            Log.i("IlhamAdhan", "Inexact fallback scheduled for ${next.kind}")
        }
        Log.i("IlhamAdhan", "Next alarm: ${next.kind} at ${next.timeMillis}")
    }

    fun cancel() {
        val intent = Intent(context, AdhanReceiver::class.java).setAction(AdhanReceiver.ACTION_ADHAN)
        val pending = PendingIntent.getBroadcast(
            context, 1001, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarms.cancel(pending)
    }
}
