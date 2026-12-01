package com.wireriot.radiobingo

import android.content.Context
import android.telephony.SmsManager

/** Sends a text from the phone's own number. */
object SmsSender {
    fun send(ctx: Context, text: String): Result<Unit> = runCatching {
        require(Config.STATION_NUMBER.isNotEmpty()) { "Config.STATION_NUMBER is not set" }
        ctx.getSystemService(SmsManager::class.java)
            .sendTextMessage(Config.STATION_NUMBER, null, text, null, null)
    }
}
