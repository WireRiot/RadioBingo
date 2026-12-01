package com.wireriot.radiobingo

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.ZonedDateTime

/** Exact alarms that wake the app shortly before each listening window. */
object Schedule {
    /** Start and end of the next listening window after [now]. */
    fun nextWindow(ctx: Context, now: ZonedDateTime, skipThrough: ZonedDateTime? = null): Pair<ZonedDateTime, ZonedDateTime> {
        // TODO: respect Config.FIRST_HOUR..LAST_HOUR and skipThrough
        val start = now.plusHours(1).withMinute(0).withSecond(0).withNano(0).minusMinutes(Config.LEAD_MIN)
        return start to start.plusMinutes(Config.LEAD_MIN + Config.TAIL_MIN)
    }

    fun scheduleNext(ctx: Context, skipThrough: ZonedDateTime? = null) {
        if (!Store.enabled(ctx)) return
        val (start, _) = nextWindow(ctx, ZonedDateTime.now(), skipThrough)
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
