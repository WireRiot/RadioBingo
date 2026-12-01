package com.wireriot.radiobingo

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder

/** Foreground service: streams the station, runs on-device speech recognition and acts on matches. */
class ListenService : Service() {
    companion object {
        const val EXTRA_TEST = "test"
        const val ACTION_STOP = "stop"
        private const val CHANNEL = "listen"
        private const val ONGOING_ID = 1
    }

    @Volatile private var stopped = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopped = true
            stopSelf()
            return START_NOT_STICKY
        }
        createChannels()
        startForeground(ONGOING_ID, ongoing("Listening"))
        val test = intent?.getBooleanExtra(EXTRA_TEST, false) ?: false
        Thread {
            try {
                listen(test)
            } finally {
                Schedule.scheduleNext(this)
                stopSelf()
            }
        }.start()
        return START_NOT_STICKY
    }

    private fun listen(test: Boolean) {
        // TODO: StreamDecoder -> Vosk recognizer -> Detector.calls -> onCalls
        Store.log(this, if (test) "test listen" else "listen")
    }

    private fun onCalls(calls: List<Pair<Char, Int>>, week: Int) {
        val new = Store.addCalled(this, week, calls.map { it.second })
        if (new.isEmpty()) return
        val names = calls.filter { it.second in new }.joinToString(", ") { "${it.first}-${it.second}" }
        Store.log(this, "week $week called: $names")
        val card = Store.card(this, week) ?: return alert("Bingo Bells", "Called: $names (no week $week card entered)")
        val called = Store.called(this, week)
        if (Bingo.winningLines(card, called).isNotEmpty()) {
            alert("BINGO!", "Called: $names. Call Hub City Radio now - first caller wins!")
        } else {
            alert("Bingo Bells", "Called: $names. Need ${Bingo.closest(card, called)}")
        }
    }

    private fun alert(title: String, text: String) {
        // TODO: high-priority notification with sound
        Store.log(this, "$title: $text")
    }

    private fun createChannels() {
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(CHANNEL, "Listening", NotificationManager.IMPORTANCE_LOW))
    }

    private fun openApp() = PendingIntent.getActivity(
        this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
    )

    private fun ongoing(text: String): Notification =
        Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_radio)
            .setContentTitle("RadioBingo")
            .setContentText(text)
            .setContentIntent(openApp())
            .setOngoing(true)
            .build()
}

fun Context.startListening(test: Boolean) =
    startForegroundService(Intent(this, ListenService::class.java).putExtra(ListenService.EXTRA_TEST, test))
