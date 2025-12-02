package app.rydd.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.THURSDAY
import java.time.LocalDate

class RepeatRuleTest {
    private fun date(month: Int, day: Int) = LocalDate.of(2026, month, day)

    @Test
    fun `every day`() {
        val rule = RepeatRule(unit = RepeatUnit.DAY)
        assertEquals(date(2, 15), rule.nextAfter(date(2, 14), date(2, 14)))
    }

    @Test
    fun `a missed fixed repeat skips to the next one after today`() {
        val rule = RepeatRule(unit = RepeatUnit.WEEK, interval = 2)
        assertEquals(date(3, 2), rule.nextAfter(from = date(2, 20), anchor = date(2, 2)))
    }

    @Test
    fun `weekly on chosen days`() {
        val rule = RepeatRule(unit = RepeatUnit.WEEK, weekdays = setOf(MONDAY, THURSDAY))
        // Mon 16 Feb 2026 -> Thu 19 Feb -> Mon 23 Feb
        assertEquals(date(2, 19), rule.nextAfter(date(2, 16), date(2, 16)))
        assertEquals(date(2, 23), rule.nextAfter(date(2, 19), date(2, 16)))
    }

    @Test
    fun `every other week on chosen days skips the weeks in between`() {
        val rule = RepeatRule(unit = RepeatUnit.WEEK, interval = 2, weekdays = setOf(MONDAY))
        assertEquals(date(3, 2), rule.nextAfter(date(2, 16), date(2, 16)))
    }

    @Test
    fun `monthly keeps the day and clamps short months`() {
        val rule = RepeatRule(unit = RepeatUnit.MONTH)
        assertEquals(date(2, 28), rule.nextAfter(date(1, 31), date(1, 31)))
    }

    @Test
    fun `after completion counts from the day it was done`() {
        val rule = RepeatRule(afterCompletion = true, unit = RepeatUnit.DAY, interval = 3)
        assertEquals(date(2, 20), rule.nextAfterCompletion(date(2, 17)))
    }

    @Test
    fun `encodes and decodes`() {
        val rule = RepeatRule(afterCompletion = false, unit = RepeatUnit.WEEK, interval = 2, weekdays = setOf(MONDAY, THURSDAY))
        assertEquals(rule, RepeatRule.decode(rule.encode()))
    }
}
