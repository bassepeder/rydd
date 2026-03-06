package app.rydd.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.Month
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale

sealed interface When {
    data object Today : When
    data object Evening : When
    data object Someday : When
    data class On(val date: LocalDate) : When
}

data class Suggestion(val choice: When, val time: LocalTime? = null)

// Weekday and month names come from the locale, the rest is listed here.
data class DateWords(
    val today: List<String>,
    val evening: List<String>,
    val tomorrow: List<String>,
    val someday: List<String>,
    val next: List<String>,
    val inPrefix: List<String>,
    val at: List<String>,
    val days: List<String>,
    val weeks: List<String>,
    val months: List<String>,
    val years: List<String>,
    val week: List<String>,
    val month: List<String>,
    val pm: List<String>,
    val am: List<String>,
) {
    companion object {
        val English = DateWords(
            today = listOf("today", "tod"),
            evening = listOf("this evening", "evening", "tonight", "eve"),
            tomorrow = listOf("tomorrow", "tmrw", "tmr", "tom"),
            someday = listOf("someday"),
            next = listOf("next"),
            inPrefix = listOf("in"),
            at = listOf("at", "@"),
            days = listOf("days", "day", "d"),
            weeks = listOf("weeks", "week", "wk", "w"),
            months = listOf("months", "month", "mo"),
            years = listOf("years", "year", "yr", "y"),
            week = listOf("week"),
            month = listOf("month"),
            pm = listOf("pm", "p"),
            am = listOf("am", "a"),
        )

        val Norwegian = DateWords(
            today = listOf("i dag", "idag"),
            evening = listOf("i kveld", "ikveld", "kveld"),
            tomorrow = listOf("i morgen", "imorgen"),
            someday = listOf("en gang", "engang"),
            next = listOf("neste"),
            inPrefix = listOf("om"),
            at = listOf("klokka", "klokken", "kl.", "kl", "@"),
            days = listOf("dager", "dag", "d"),
            weeks = listOf("uker", "uke", "u"),
            months = listOf("måneder", "måned", "mnd"),
            years = listOf("år"),
            week = listOf("uke"),
            month = listOf("måned"),
            pm = emptyList(),
            am = emptyList(),
        )

        fun forLocale(locale: Locale): DateWords = when (locale.language) {
            "nb", "nn", "no" -> Norwegian
            else -> English
        }
    }
}

class DateParser(
    private val locale: Locale = Locale.getDefault(),
    private val words: DateWords = DateWords.forLocale(locale),
    private val firstDayOfWeek: DayOfWeek = WeekFields.of(locale).firstDayOfWeek,
) {
    private val monthFirst = java.text.DateFormat.getDateInstance(java.text.DateFormat.SHORT, locale)
        .let { (it as? java.text.SimpleDateFormat)?.toPattern()?.trimStart()?.firstOrNull { c -> c == 'M' || c == 'd' } == 'M' }

    fun suggest(input: String, today: LocalDate): List<Suggestion> {
        val text = input.trim().lowercase(locale).replace(Regex("\\s+"), " ")
        if (text.isEmpty()) return emptyList()
        val (datePart, time) = splitTime(text)
        val results = LinkedHashSet<Suggestion>()
        if (datePart.isEmpty() && time != null) {
            results += Suggestion(When.Today, time)
            results += Suggestion(When.On(today.plusDays(1)), time)
        } else {
            for (choice in dates(datePart, today)) results += Suggestion(choice, time)
        }
        return results.take(6)
    }

    private fun dates(text: String, today: LocalDate): List<When> {
        val out = mutableListOf<When>()
        fun phrase(options: List<String>, choice: When) {
            if (options.any { it.startsWith(text) || text == it }) out += choice
        }
        phrase(words.today, When.Today)
        phrase(words.evening, When.Evening)
        phrase(words.tomorrow, When.On(today.plusDays(1)))
        phrase(words.someday, When.Someday)

        weekday(text, today)?.let(out::addAll)
        relative(text, today)?.let(out::add)
        nextPeriod(text, today)?.let(out::add)
        monthDay(text, today)?.let(out::addAll)
        numeric(text, today)?.let(out::add)
        return out.map { if (it is When.On && it.date == today) When.Today else it }.distinct()
    }

    private fun weekday(text: String, today: LocalDate): List<When>? {
        val next = words.next.firstOrNull { text.startsWith("$it ") }
        val name = if (next != null) text.removePrefix("$next ").trim() else text
        if (name.length < 2) return null
        val matches = DayOfWeek.entries.filter { day ->
            day.getDisplayName(TextStyle.FULL, locale).lowercase(locale).startsWith(name)
        }
        if (matches.isEmpty()) return null
        return matches
            .map { day ->
                val coming = today.with(TemporalAdjusters.next(day))
                When.On(if (next != null) nextWeekOf(today).with(TemporalAdjusters.nextOrSame(day)) else coming)
            }
            .sortedBy { it.date }
    }

    private fun isDay(text: String): Boolean {
        if (text.length < 2) return false
        if ((words.today + words.evening + words.tomorrow).any { it.startsWith(text) }) return true
        val next = words.next.firstOrNull { text.startsWith("$it ") }
        val name = if (next != null) text.removePrefix("$next ").trim() else text
        return name.length >= 2 && DayOfWeek.entries.any { it.getDisplayName(TextStyle.FULL, locale).lowercase(locale).startsWith(name) }
    }

    private fun nextWeekOf(today: LocalDate): LocalDate =
        today.with(TemporalAdjusters.next(firstDayOfWeek))

    private fun relative(text: String, today: LocalDate): When? {
        val prefix = words.inPrefix.firstOrNull { text.startsWith("$it ") }
        val rest = if (prefix != null) text.removePrefix("$prefix ").trim() else text
        val match = Regex("^(\\d{1,3}|a|an)\\s?([a-z]*)$").find(rest) ?: return null
        val amount = match.groupValues[1].toIntOrNull() ?: 1
        val unit = match.groupValues[2]
        if (prefix == null && match.groupValues[1].toIntOrNull() == null) return null
        if (unit.isEmpty()) return if (prefix != null) When.On(today.plusDays(amount.toLong())) else null
        fun matches(options: List<String>) = options.any { it == unit || (unit.length >= 2 && it.startsWith(unit)) }
        val date = when {
            matches(words.months) -> today.plusMonths(amount.toLong())
            matches(words.days) -> today.plusDays(amount.toLong())
            matches(words.weeks) -> today.plusWeeks(amount.toLong())
            matches(words.years) -> today.plusYears(amount.toLong())
            else -> return null
        }
        return When.On(date)
    }

    private fun nextPeriod(text: String, today: LocalDate): When? {
        val next = words.next.firstOrNull { text.startsWith("$it ") } ?: return null
        val rest = text.removePrefix("$next ").trim()
        if (rest.isEmpty()) return null
        return when {
            words.week.any { it.startsWith(rest) } -> When.On(nextWeekOf(today))
            words.month.any { it.startsWith(rest) } -> When.On(today.plusMonths(1).withDayOfMonth(1))
            else -> null
        }
    }

    private fun monthDay(text: String, today: LocalDate): List<When>? {
        val parts = text.replace(".", " ").split(" ").filter { it.isNotEmpty() }
        if (parts.isEmpty() || parts.size > 3) return null
        val dayToken = parts.firstOrNull { it.trimEnd('s', 't', 'n', 'd', 'r', 'h').toIntOrNull() != null }
        val monthToken = parts.firstOrNull { it != dayToken && it.toIntOrNull() == null } ?: return null
        if (monthToken.length < 2) return null
        val months = Month.entries.filter { month ->
            month.getDisplayName(TextStyle.FULL, locale).lowercase(locale).startsWith(monthToken) ||
                month.getDisplayName(TextStyle.SHORT, locale).lowercase(locale).trimEnd('.') == monthToken
        }
        if (months.isEmpty()) return null
        val day = dayToken?.trimEnd('s', 't', 'n', 'd', 'r', 'h')?.toIntOrNull() ?: 1
        val year = parts.firstOrNull { it.length == 4 && it.toIntOrNull() != null }?.toInt()
        return months.mapNotNull { month ->
            val candidate = runCatching { LocalDate.of(year ?: today.year, month, day) }.getOrNull() ?: return@mapNotNull null
            When.On(if (year == null && candidate < today) candidate.plusYears(1) else candidate)
        }
    }

    private fun numeric(text: String, today: LocalDate): When? {
        Regex("^(\\d{1,2})(st|nd|rd|th)?$").find(text)?.let {
            val day = it.groupValues[1].toInt()
            if (day !in 1..31) return null
            var month = today.withDayOfMonth(1)
            if (day <= today.dayOfMonth) month = month.plusMonths(1)
            repeat(12) {
                if (day <= month.lengthOfMonth()) return When.On(month.withDayOfMonth(day))
                month = month.plusMonths(1)
            }
            return null
        }
        val match = Regex("^(\\d{1,2})[./-](\\d{1,2})(?:[./-](\\d{2,4}))?$").find(text) ?: return null
        val a = match.groupValues[1].toInt()
        val b = match.groupValues[2].toInt()
        val (month, day) = if (monthFirst) a to b else b to a
        val year = match.groupValues[3].toIntOrNull()?.let { if (it < 100) 2000 + it else it }
        val date = runCatching { LocalDate.of(year ?: today.year, month, day) }.getOrNull() ?: return null
        return When.On(if (year == null && date < today) date.plusYears(1) else date)
    }

    // "fri 8pm", "tomorrow at 14:30", "2p"
    private fun splitTime(text: String): Pair<String, LocalTime?> {
        val atWords = words.at.joinToString("|") { Regex.escape(it) }
        val suffixes = (words.pm + words.am).sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) }
        val pattern = Regex("(?:^|\\s)(?:(?:$atWords)\\s?)?(\\d{1,2})(?::(\\d{2}))?\\s?($suffixes)?$")
        val match = pattern.find(text) ?: return text to null
        val suffix = match.groupValues[3]
        val hasMinutes = match.groupValues[2].isNotEmpty()
        val hasAt = match.value.trim().let { v -> words.at.any { v.startsWith(it) } }
        // A bare number is only a time after a day, so "tomorrow 9" is nine o'clock but "dec 9" stays a date.
        if (suffix.isEmpty() && !hasMinutes && !hasAt && !isDay(text.substring(0, match.range.first).trim())) return text to null
        var hour = match.groupValues[1].toInt()
        val minute = match.groupValues[2].toIntOrNull() ?: 0
        if (suffix in words.pm && hour < 12) hour += 12
        if (suffix in words.am && hour == 12) hour = 0
        if (hour > 23 || minute > 59) return text to null
        return text.substring(0, match.range.first).trim() to LocalTime.of(hour, minute)
    }
}
