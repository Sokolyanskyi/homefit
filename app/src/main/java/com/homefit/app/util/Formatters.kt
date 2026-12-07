package com.homefit.app.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

object Formatters {

    private val zone: ZoneId = ZoneId.systemDefault()

    fun toLocalDate(epochMillis: Long): LocalDate =
        Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()

    private val dayMonth: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM", Locale("ru"))
    private val dayMonthYear: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("ru"))
    private val time: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun workoutDate(epochMillis: Long): String {
        val localDateTime = Instant.ofEpochMilli(epochMillis).atZone(zone)
        val date = localDateTime.toLocalDate()
        return when (date) {
            LocalDate.now() -> "Сегодня, ${time.format(localDateTime)}"
            LocalDate.now().minusDays(1) -> "Вчера, ${time.format(localDateTime)}"
            else -> "${dayMonth.format(date)}, ${time.format(localDateTime)}"
        }
    }

    fun fullDate(epochMillis: Long): String =
        dayMonthYear.format(toLocalDate(epochMillis))

    fun dateShort(date: LocalDate): String = dayMonth.format(date)

    fun weekdayShort(epochMillis: Long): String =
        toLocalDate(epochMillis).dayOfWeek.getDisplayName(TextStyle.SHORT, Locale("ru"))

    /** Короткое имя дня недели: «Пн», «Вт»… */
    fun weekdayShort(date: LocalDate): String =
        date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale("ru"))

    /** Короткая длительность без секунд: «2 ч 25 м», «45 м». */
    fun durationShort(totalSeconds: Long): String {
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        return when {
            h > 0 -> if (m > 0) "$h ч $m м" else "$h ч"
            else -> "${maxOf(m, if (totalSeconds > 0) 1 else 0)} м"
        }
    }

    fun duration(totalSeconds: Long): String {
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        return when {
            h > 0 -> "%d:%02d:%02d".format(h, m, s)
            else -> "%d:%02d".format(m, s)
        }
    }

    fun volume(value: Double): String = when {
        value >= 10000 -> "${(value / 1000).toInt()} тыс."
        value >= 1000 -> "%.1f тыс.".format(value / 1000)
        value % 1.0 == 0.0 -> value.toInt().toString()
        else -> "%.1f".format(value)
    }

    /** Объём с единицей измерения «кг». */
    fun volumeWithUnit(value: Double): String = "${volume(value)} кг"

    /**
     * Склонение русских числительных:
     * pluralize(1, "подход", "подхода", "подходов") -> "1 подход"
     * pluralize(21, "день", "дня", "дней") -> "21 день"
     */
    fun pluralize(count: Int, one: String, few: String, many: String): String {
        val n = kotlin.math.abs(count)
        val tail100 = n % 100
        val tail10 = n % 10
        val word = when {
            tail100 in 11..19 -> many
            tail10 == 1 -> one
            tail10 in 2..4 -> few
            else -> many
        }
        return "$count $word"
    }

    fun setsCount(count: Int): String = pluralize(count, "подход", "подхода", "подходов")

    fun daysCount(count: Int): String = pluralize(count, "день", "дня", "дней")

    fun exercisesCount(count: Int): String = pluralize(count, "упражнение", "упражнения", "упражнений")

    fun weight(w: Float): String =
        if (w % 1f == 0f) w.toInt().toString() else w.toString()

    /**
     * Вес с локальным разделителем (ru даёт запятую): «82,4».
     * weight() выше печатает через toString() — там всегда точка.
     */
    fun weightNum(w: Float): String =
        if (w % 1f == 0f) w.toInt().toString() else "%.1f".format(w)

    /** Вес с единицей измерения: «82,4 кг». */
    fun weightKg(w: Float): String = "${weightNum(w)} кг"

    /** Подписанное изменение веса: «+0,8», «−1,2», «0». */
    fun deltaKg(v: Float): String =
        (if (v > 0f) "+" else if (v < 0f) "−" else "") + weightNum(kotlin.math.abs(v))

    fun mondayOfWeek(date: LocalDate): LocalDate =
        date.minusDays((date.dayOfWeek.value - 1).toLong())

    /** Начало суток в epoch-миллисекундах — для запросов «с понедельника». */
    fun startOfDayMillis(date: LocalDate): Long =
        date.atStartOfDay(zone).toInstant().toEpochMilli()
}
