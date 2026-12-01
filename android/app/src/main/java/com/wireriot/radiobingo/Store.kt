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

    fun card(ctx: Context, week: Int): List<List<Int>>? =
        prefs(ctx).getString("card-$week", null)?.let { runCatching { Bingo.parseCard(it) }.getOrNull() }
    fun setCard(ctx: Context, week: Int, text: String) = prefs(ctx).edit().putString("card-$week", text).apply()

    fun called(ctx: Context, week: Int): Set<Int> =
        prefs(ctx).getString("called-$week", "")!!.split(",").mapNotNull { it.toIntOrNull() }.toSet()

    /** Records [numbers] for [week]; returns the ones that are new. */
    fun addCalled(ctx: Context, week: Int, numbers: List<Int>): List<Int> {
        val have = called(ctx, week)
        val new = numbers.filter { it !in have }.distinct()
        if (new.isNotEmpty()) prefs(ctx).edit().putString("called-$week", (have + new).joinToString(",")).apply()
        return new
    }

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
