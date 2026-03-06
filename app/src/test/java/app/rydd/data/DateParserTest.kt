package app.rydd.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

class DateParserTest {
    // A Wednesday.
    private val today = LocalDate.of(2025, 7, 23)
    private val parser = DateParser(Locale.UK)

    private fun first(input: String) = parser.suggest(input, today).first()
    private fun on(month: Int, day: Int, year: Int = 2025) = When.On(LocalDate.of(year, month, day))

    @Test
    fun `short words`() {
        assertEquals(When.Today, first("tod").choice)
        assertEquals(on(7, 24), first("tom").choice)
        assertEquals(When.Evening, first("evening").choice)
        assertEquals(When.Evening, first("tonight").choice)
        assertEquals(When.Someday, first("some").choice)
    }

    @Test
    fun `a single letter offers everything it could start`() {
        val choices = parser.suggest("t", today).map { it.choice }
        assertTrue(When.Today in choices)
        assertTrue(on(7, 24) in choices)
    }

    @Test
    fun weekdays() {
        assertEquals(on(7, 25), first("fri").choice)
        assertEquals(on(7, 25), first("friday").choice)
        assertEquals(on(7, 30), first("wed").choice)
        assertEquals(on(8, 1), first("next fri").choice)
    }

    @Test
    fun `relative amounts`() {
        assertEquals(on(7, 26), first("in 3 days").choice)
        assertEquals(on(8, 9), first("17d").choice)
        assertEquals(on(8, 6), first("2w").choice)
        assertEquals(on(9, 23), first("in 2 months").choice)
        assertEquals(on(7, 30), first("in a week").choice)
        assertEquals(on(7, 28), first("next week").choice)
        assertEquals(on(8, 1), first("next month").choice)
    }

    @Test
    fun `month names`() {
        assertEquals(on(12, 24), first("dec 24").choice)
        assertEquals(on(12, 24), first("24 december").choice)
        assertEquals(on(1, 3, 2026), first("jan 3").choice)
        assertEquals(on(3, 1, 2026), first("mar").choice)
    }

    @Test
    fun `day numbers`() {
        assertEquals(on(8, 5), first("5th").choice)
        assertEquals(on(7, 30), first("30").choice)
        assertEquals(on(12, 24), first("24/12").choice)
        assertEquals(on(12, 24), first("24.12").choice)
    }

    @Test
    fun `month first in the US`() {
        assertEquals(on(12, 24), DateParser(Locale.US).suggest("12/24", today).first().choice)
    }

    @Test
    fun times() {
        assertEquals(Suggestion(on(7, 25), LocalTime.of(20, 0)), first("fri 8pm"))
        assertEquals(Suggestion(When.Today, LocalTime.of(14, 0)), first("2p"))
        assertEquals(Suggestion(on(7, 24), LocalTime.of(9, 30)), first("tomorrow at 9:30"))
    }

    @Test
    fun `nothing for nonsense`() {
        assertTrue(parser.suggest("", today).isEmpty())
        assertTrue(parser.suggest("banana", today).isEmpty())
    }

    @Test
    fun `a bare hour after a day is a time`() {
        assertEquals(Suggestion(on(7, 24), LocalTime.of(9, 0)), first("tomorrow 9"))
        assertEquals(Suggestion(on(7, 25), LocalTime.of(13, 0)), first("fri 13"))
        assertEquals(Suggestion(on(12, 9)), first("dec 9"))
    }
}
