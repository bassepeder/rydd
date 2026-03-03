package app.rydd.ui.format

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.rydd.R
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
@ReadOnlyComposable
private fun locale(): Locale = LocalConfiguration.current.locales[0]

fun shortDate(date: LocalDate, today: LocalDate, locale: Locale): String {
    val skeleton = if (date.year == today.year) "EEEdMMM" else "EEEdMMMy"
    return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale).format(date)
}

@Composable
@ReadOnlyComposable
fun dayLabel(date: LocalDate, today: LocalDate): String {
    val days = ChronoUnit.DAYS.between(today, date)
    return when {
        days == 0L -> stringResource(R.string.day_today)
        days == 1L -> stringResource(R.string.day_tomorrow)
        days in 2..6 -> date.dayOfWeek.getDisplayName(TextStyle.FULL, locale()).capitalized(locale())
        else -> shortDate(date, today, locale())
    }
}

// Leave the year off unless it's most of a year away.
@Composable
@ReadOnlyComposable
fun tagLabel(date: LocalDate, today: LocalDate): String {
    val days = ChronoUnit.DAYS.between(today, date)
    if (days in 0..6) return dayLabel(date, today)
    val skeleton = if (date.year == today.year || days < 300) "MMMd" else "MMMdy"
    return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale(), skeleton), locale()).format(date)
}

@Composable
@ReadOnlyComposable
fun deadlineLabel(deadline: LocalDate, today: LocalDate): String {
    val days = ChronoUnit.DAYS.between(today, deadline).toInt()
    return when {
        days == 0 -> stringResource(R.string.deadline_today)
        days > 0 -> pluralStringResource(R.plurals.deadline_days_left, days, days)
        days == -1 -> stringResource(R.string.deadline_yesterday)
        else -> pluralStringResource(R.plurals.deadline_days_ago, -days, -days)
    }
}

@Composable
@ReadOnlyComposable
fun shortDate(date: LocalDate, today: LocalDate): String = shortDate(date, today, locale())

@Composable
@ReadOnlyComposable
fun timeLabel(time: LocalTime): String = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale()).format(time)

// Norwegian weekdays and months are lower case, but a label on its own starts with a capital.
fun String.capitalized(locale: Locale): String = replaceFirstChar { it.titlecase(locale) }
