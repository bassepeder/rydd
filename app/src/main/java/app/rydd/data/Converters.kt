package app.rydd.data

import androidx.room.TypeConverter
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

class Converters {
    @TypeConverter fun dateToDay(date: LocalDate?): Long? = date?.toEpochDay()
    @TypeConverter fun dayToDate(day: Long?): LocalDate? = day?.let(LocalDate::ofEpochDay)
    @TypeConverter fun instantToMillis(instant: Instant?): Long? = instant?.toEpochMilli()
    @TypeConverter fun millisToInstant(millis: Long?): Instant? = millis?.let(Instant::ofEpochMilli)
    @TypeConverter fun timeToMinutes(time: LocalTime?): Int? = time?.let { it.hour * 60 + it.minute }
    @TypeConverter fun minutesToTime(minutes: Int?): LocalTime? = minutes?.let { LocalTime.of(it / 60, it % 60) }
}
