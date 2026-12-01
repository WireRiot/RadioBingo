package com.wireriot.radiobingo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DetectorTest {
    @Test
    fun letterAndDigits() {
        assertEquals(listOf('B' to 7, 'N' to 42, 'O' to 68), Detector.calls("Your Bingo Bells numbers: B 7, N-42 and O 68."))
    }

    @Test
    fun gluedAndWords() {
        assertEquals(listOf('G' to 52, 'I' to 23), Detector.calls("first up G52, then under the I, twenty-three"))
    }

    @Test
    fun asIn() {
        assertEquals(listOf('B' to 14), Detector.calls("that's B as in boy, fourteen"))
    }

    @Test
    fun numberMustFitColumn() {
        assertEquals(emptyList<Pair<Char, Int>>(), Detector.calls("I 5 minutes ago, B 40, O 3"))
    }

    @Test
    fun repeatsCollapse() {
        assertEquals(listOf('G' to 52), Detector.calls("G 52. Again, that's G 52."))
    }

    @Test
    fun ordinarySpeech() {
        assertEquals(emptyList<Pair<Char, Int>>(), Detector.calls("It's 12 degrees at 7:40 and the high is 20."))
    }

    private val card = Bingo.parseCard(
        """
        1 16 31 46 61
        2 17 32 47 62
        3 18 FREE 48 63
        4 19 34 49 64
        5 20 35 50 65
        """.trimIndent(),
    )

    @Test
    fun bingoRowAndDiagonal() {
        assertEquals(listOf(listOf(3, 18, 0, 48, 63)), Bingo.winningLines(card, setOf(3, 18, 48, 63)))
        assertTrue(Bingo.winningLines(card, setOf(1, 17, 49, 65)).isNotEmpty())
        assertEquals(listOf(5), Bingo.closest(card, setOf(1, 2, 3, 4)))
    }

    @Test
    fun weeks() {
        assertEquals(1, Bingo.weekOf(LocalDate.of(2026, 11, 30)))
        assertEquals(1, Bingo.weekOf(LocalDate.of(2026, 12, 4)))
        assertEquals(2, Bingo.weekOf(LocalDate.of(2026, 12, 7)))
        assertEquals(4, Bingo.weekOf(LocalDate.of(2026, 12, 23)))
        assertNull(Bingo.weekOf(LocalDate.of(2026, 12, 24)))
    }
}
