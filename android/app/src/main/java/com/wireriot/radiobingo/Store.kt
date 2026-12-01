package com.wireriot.radiobingo

import android.content.Context
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Preferences plus append-only log files in app storage. */
object Store {
    private const val PREFS = "radiobingo"
    private val STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun enabled(ctx: Context) = prefs(ctx).getBoolean("enabled", false)
    fun setEnabled(ctx: Context, on: Boolean) = prefs(ctx).edit().putBoolean("enabled", on).apply()

    fun nextListen(ctx: Context): String? = prefs(ctx).getString("next", null)
    fun setNextListen(ctx: Context, text: String?) = prefs(ctx).edit().putString("next", text).apply()

    fun log(ctx: Context, msg: String) = append(File(ctx.filesDir, "events.log"), msg)
    fun transcript(ctx: Context, label: String, text: String) =
        append(File(ctx.filesDir, "transcripts.log"), "[$label] $text")

    fun readLog(ctx: Context, lines: Int = 150): String {
        val f = File(ctx.filesDir, "events.log")
        if (!f.exists()) return ""
        return f.readLines().takeLast(lines).reversed().joinToString("\n")
    }

    private fun append(f: File, msg: String) {
        f.appendText("${LocalDateTime.now().format(STAMP)}  $msg\n")
    }
}
