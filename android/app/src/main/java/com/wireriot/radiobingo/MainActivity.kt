package com.wireriot.radiobingo

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/** On/off switch, test button and recent log. */
class MainActivity : Activity() {
    private lateinit var toggle: Button
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        toggle = Button(this).apply {
            setOnClickListener {
                val on = !Store.enabled(this@MainActivity)
                Store.setEnabled(this@MainActivity, on)
                if (on) Schedule.scheduleNext(this@MainActivity) else Schedule.cancel(this@MainActivity)
                refresh()
            }
        }
        val test = Button(this).apply {
            text = "Test listen"
            setOnClickListener { startListening(test = true) }
        }
        status = TextView(this)
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
            addView(toggle)
            addView(test)
            addView(status)
        })
        val missing = neededPermissions().filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) requestPermissions(missing.toTypedArray(), 1)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun neededPermissions() = buildList {
        add(Manifest.permission.SEND_SMS)
        if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun refresh() {
        val on = Store.enabled(this)
        toggle.text = if (on) "Turn off" else "Turn on"
        status.text = buildString {
            appendLine(if (on) "Next listen: ${Store.nextListen(this@MainActivity) ?: "-"}" else "Off")
            appendLine()
            append(Store.readLog(this@MainActivity))
        }
    }
}
