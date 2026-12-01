package com.wireriot.radiobingo

/**
 * Finds bingo calls ("B 7", "N-42", "G52", "under the I, twenty three") in recognizer output.
 * A call only counts when the number fits its letter's column, which filters out ordinary speech.
 */
object Detector {
    val COLUMNS = mapOf('B' to 1..15, 'I' to 16..30, 'N' to 31..45, 'G' to 46..60, 'O' to 61..75)

    private val ONES = ("zero one two three four five six seven eight nine ten eleven twelve thirteen fourteen " +
        "fifteen sixteen seventeen eighteen nineteen").split(" ").withIndex().associate { (i, w) -> w to i }
    private val TENS = mapOf("twenty" to 20, "thirty" to 30, "forty" to 40, "fourty" to 40, "fifty" to 50,
        "sixty" to 60, "seventy" to 70)
    // How the recognizer tends to write each spoken letter. "and"/"a" are left out on purpose: too common.
    private val LETTERS = mapOf("b" to 'B', "be" to 'B', "bee" to 'B', "i" to 'I', "eye" to 'I', "n" to 'N',
        "en" to 'N', "g" to 'G', "gee" to 'G', "ji" to 'G', "o" to 'O', "oh" to 'O')

    private val NUM = """\d{1,2}|(?:${TENS.keys.joinToString("|")})(?:[- ](?:${ONES.keys.drop(1).take(9).joinToString("|")}))?|""" +
        ONES.keys.sortedByDescending { it.length }.joinToString("|")
    private val CALL = Regex(
        """\b(${LETTERS.keys.sortedByDescending { it.length }.joinToString("|")})(?:\s*[-.,:]\s*|\s+)(?:as in \w+[\s,]+)?($NUM)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val GLUED = Regex("""\b([BINGO])-?(\d{1,2})\b""", RegexOption.IGNORE_CASE)

    private fun number(s: String): Int {
        val w = s.lowercase()
        w.toIntOrNull()?.let { return it }
        ONES[w]?.let { return it }
        val parts = w.split(Regex("[- ]"))
        return TENS.getValue(parts[0]) + (parts.getOrNull(1)?.let { ONES.getValue(it) } ?: 0)
    }

    /** Calls in [text], in order, without repeats. */
    fun calls(text: String): List<Pair<Char, Int>> {
        val found = linkedMapOf<Pair<Char, Int>, Int>()
        for (m in CALL.findAll(text) + GLUED.findAll(text)) {
            val letter = LETTERS[m.groupValues[1].lowercase()] ?: m.groupValues[1].uppercase()[0]
            val n = number(m.groupValues[2])
            if (n in COLUMNS.getValue(letter)) found.putIfAbsent(letter to n, m.range.first)
        }
        return found.entries.sortedBy { it.value }.map { it.key }
    }
}
