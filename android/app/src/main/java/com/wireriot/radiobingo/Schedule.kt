package com.wireriot.radiobingo

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.ZonedDateTime

/** Exact alarms that wake the app shortly before each listening window. */
object Schedule {
    /** Start and end of the next weekday listening window after [now], or null once the promotion is over. */
    fun nextWindow(now: ZonedDateTime, skipThrough: ZonedDateTime? = null): Pair<ZonedDateTime, ZonedDateTime>? {
        val after = maxOf(now, skipThrough ?: now).withZoneSameInstant(Config.ZONE)
        var day = maxOf(after.toLocalDate(), Config.FIRST_DAY)
        while (day <= Config.LAST_DAY) {
            if (day.dayOfWeek.value <= 5) {
                for (t in Config.CALL_TIMES) {
                    val at = ZonedDateTime.of(day, t, Config.ZONE)
                    val start = at.minusMinutes(Config.LEAD_MIN)
                    val end = at.plusMinutes(Config.TAIL_MIN)
                    if (end > after) return maxOf(start, after) to end
                }
            }
            day = day.plusDays(1)
        }
        return null
    }

    fun scheduleNext(ctx: Context, skipThrough: ZonedDateTime? = null) {
        if (!Store.enabled(ctx)) return
        val (start, _) = nextWindow(ZonedDateTime.now(), skipThrough) ?: return cancel(ctx)
        ctx.getSystemService(AlarmManager::class.java)
            .setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, start.toInstant().toEpochMilli(), alarmIntent(ctx))
        Store.setNextListen(ctx, start.toString())
    }

    fun cancel(ctx: Context) {
        ctx.getSystemService(AlarmManager::class.java).cancel(alarmIntent(ctx))
        Store.setNextListen(ctx, null)
    }

    private fun alarmIntent(ctx: Context) = PendingIntent.getBroadcast(
        ctx, 0, Intent(ctx, AlarmReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        context.startListening(test = false)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Schedule.scheduleNext(context)
    }
}
