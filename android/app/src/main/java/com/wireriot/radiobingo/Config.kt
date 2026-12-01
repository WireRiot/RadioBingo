package com.wireriot.radiobingo

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Bingo Bells on Hub City Radio: weekdays Nov 30 - Dec 23 2026, numbers at 7:40 AM, 12:00 PM and 5:00 PM. */
object Config {
    const val STREAM_URL = "https://ice24.securenetsystems.net/KQKD" // KQKD live stream (AAC/ADTS, 64 kbps)
    const val STATION_NUMBER = ""      // number to call with a bingo, digits only
    const val STATION_DISPLAY = ""

    val ZONE: ZoneId = ZoneId.of("America/Chicago")
    val FIRST_DAY: LocalDate = LocalDate.of(2026, 11, 30)
    val LAST_DAY: LocalDate = LocalDate.of(2026, 12, 23)
    val CALL_TIMES = listOf(LocalTime.of(7, 40), LocalTime.of(12, 0), LocalTime.of(17, 0))
    const val LEAD_MIN = 5L            // start listening this many minutes before each call time ...
    const val TAIL_MIN = 15L           // ... and stop this many minutes after
    const val TEST_MIN = 2L
}
