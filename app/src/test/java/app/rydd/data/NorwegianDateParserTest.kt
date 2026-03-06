package app.rydd.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

class NorwegianDateParserTest {
    // A Wednesday.
    private val today = LocalDate.of(2026, 2, 25)
    private val parser = DateParser(Locale.forLanguageTag("nb-NO"))

    private fun first(input: String) = parser.suggest(input, today).first()
    private fun on(month: Int, day: Int) = When.On(LocalDate.of(2026, month, day))

    @Test
    fun words() {
        assertEquals(When.Today, first("i dag").choice)
        assertEquals(on(2, 26), first("i morgen").choice)
        assertEquals(When.Evening, first("i kveld").choice)
        assertEquals(When.Someday, first("en gang").choice)
    }

    @Test
    fun weekdays() {
        assertEquals(on(2, 27), first("fre").choice)
        assertEquals(on(3, 6), first("neste fredag").choice)
    }

    @Test
    fun amounts() {
        assertEquals(on(2, 28), first("om 3 dager").choice)
        assertEquals(on(3, 11), first("2u").choice)
        assertEquals(on(3, 2), first("neste uke").choice)
    }

    @Test
    fun dates() {
        assertEquals(When.On(LocalDate.of(2026, 12, 24)), first("24. des").choice)
        assertEquals(When.On(LocalDate.of(2026, 5, 17)), first("17.5").choice)
    }

    @Test
    fun times() {
        assertEquals(Suggestion(on(2, 27), LocalTime.of(20, 0)), first("fre kl 20"))
        assertEquals(Suggestion(on(2, 26), LocalTime.of(8, 30)), first("i morgen kl. 8:30"))
    }

    @Test
    fun `a bare hour after a day`() {
        assertEquals(Suggestion(on(2, 26), LocalTime.of(9, 0)), first("i morgen 9"))
    }
}
