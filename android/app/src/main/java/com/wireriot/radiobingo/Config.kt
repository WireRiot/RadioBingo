package com.wireriot.radiobingo

/** App-wide settings. Fill these in for the station and contest being watched. */
object Config {
    const val STREAM_URL = "https://ice24.securenetsystems.net/KQKD" // KQKD live stream (AAC/ADTS, 64 kbps)
    const val STATION_NUMBER = ""      // where results are texted, digits only
    const val STATION_DISPLAY = ""

    const val FIRST_HOUR = 6           // first and last listening hour, inclusive
    const val LAST_HOUR = 18
    const val LEAD_MIN = 2L            // start listening this many minutes before the hour ...
    const val TAIL_MIN = 12L           // ... and stop this many minutes after
    const val TEST_MIN = 2L
}
