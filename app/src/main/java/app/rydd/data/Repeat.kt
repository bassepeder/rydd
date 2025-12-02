package app.rydd.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

enum class RepeatUnit { DAY, WEEK, MONTH, YEAR }

data class RepeatRule(
    // "After completion" counts from the day it was done, not the calendar.
    val afterCompletion: Boolean = false,
    val unit: RepeatUnit = RepeatUnit.WEEK,
    val interval: Int = 1,
    val weekdays: Set<DayOfWeek> = emptySet(),
) {
    fun encode(): String = listOf(
        if (afterCompletion) "A" else "S",
        unit.name,
        interval.toString(),
        weekdays.sorted().joinToString(",") { it.value.toString() },
    ).joinToString("|")

    fun nextAfter(from: LocalDate, anchor: LocalDate): LocalDate {
        if (unit == RepeatUnit.WEEK && weekdays.isNotEmpty() && !afterCompletion) return nextWeekday(from, anchor)
        var next = step(anchor)
        while (next <= from) next = step(next)
        return next
    }

    fun nextAfterCompletion(done: LocalDate): LocalDate = step(done)

    private fun step(date: LocalDate): LocalDate = when (unit) {
        RepeatUnit.DAY -> date.plusDays(interval.toLong())
        RepeatUnit.WEEK -> date.plusWeeks(interval.toLong())
        RepeatUnit.MONTH -> date.plusMonths(interval.toLong())
        RepeatUnit.YEAR -> date.plusYears(interval.toLong())
    }

    // every other week and so on: skip the weeks that are off
    private fun nextWeekday(from: LocalDate, anchor: LocalDate): LocalDate {
        val anchorWeek = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        var day = from.plusDays(1)
        repeat(7 * interval + 7) {
            val week = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val weeksApart = ChronoUnit.WEEKS.between(anchorWeek, week)
            if (day.dayOfWeek in weekdays && weeksApart % interval == 0L) return day
            day = day.plusDays(1)
        }
        return day
    }

    companion object {
        fun decode(value: String?): RepeatRule? {
            val parts = value?.split("|") ?: return null
            if (parts.size != 4) return null
            return RepeatRule(
                afterCompletion = parts[0] == "A",
                unit = runCatching { RepeatUnit.valueOf(parts[1]) }.getOrDefault(RepeatUnit.WEEK),
                interval = parts[2].toIntOrNull()?.coerceAtLeast(1) ?: 1,
                weekdays = parts[3].split(",").mapNotNull { it.toIntOrNull()?.let(DayOfWeek::of) }.toSet(),
            )
        }
    }
}
