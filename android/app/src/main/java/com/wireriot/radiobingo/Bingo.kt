package com.wireriot.radiobingo

import java.time.LocalDate

/** Cards are 5x5 lists of numbers with 0 as the free space. */
object Bingo {
    /** Game week 1-4 for [day], or null outside the promotion. */
    fun weekOf(day: LocalDate): Int? =
        if (day < Config.FIRST_DAY || day > Config.LAST_DAY) null
        else (day.toEpochDay() - Config.FIRST_DAY.toEpochDay()).toInt() / 7 + 1

    /** Five lines of five numbers, FREE in the middle. */
    fun parseCard(text: String): List<List<Int>> {
        val rows = text.lines().filter { it.isNotBlank() }.map { line ->
            line.trim().split(Regex("""[\s,]+""")).map { if (it.equals("FREE", true)) 0 else it.toInt() }
        }
        require(rows.size == 5 && rows.all { it.size == 5 }) { "need 5 rows of 5 numbers" }
        return rows
    }

    fun lines(card: List<List<Int>>): List<List<Int>> =
        card + (0..4).map { c -> card.map { it[c] } } +
            listOf((0..4).map { card[it][it] }, (0..4).map { card[it][4 - it] })

    fun winningLines(card: List<List<Int>>, called: Set<Int>): List<List<Int>> =
        lines(card).filter { line -> line.all { it == 0 || it in called } }

    /** Numbers still needed on the line closest to a bingo. */
    fun closest(card: List<List<Int>>, called: Set<Int>): List<Int> =
        lines(card).map { line -> line.filter { it != 0 && it !in called } }.minBy { it.size }
}
