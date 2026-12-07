package uz.gita.task_app.data

import java.time.DayOfWeek
import java.time.LocalDate

data class Parsed(val title: String, val dueDay: Long?, val dueMinute: Int?, val priority: Int, val listName: String?)

/**
 * Reads dates, times, priority and list out of a typed task, Todoist-style:
 * "Hisobot topshirish ertaga 9:30 !1 #ish" → due tomorrow 09:30, high priority, list "ish".
 * Understands Uzbek, Russian and English words.
 */
object QuickAdd {
    private val today = setOf("bugun", "today", "сегодня")
    private val tomorrow = setOf("ertaga", "tomorrow", "завтра")
    private val dayAfter = setOf("indinga", "послезавтра")
    private val weekdays = mapOf(
        DayOfWeek.MONDAY to setOf("dushanba", "monday", "mon", "понедельник", "пн"),
        DayOfWeek.TUESDAY to setOf("seshanba", "tuesday", "tue", "вторник", "вт"),
        DayOfWeek.WEDNESDAY to setOf("chorshanba", "wednesday", "wed", "среда", "ср"),
        DayOfWeek.THURSDAY to setOf("payshanba", "thursday", "thu", "четверг", "чт"),
        DayOfWeek.FRIDAY to setOf("juma", "friday", "fri", "пятница", "пт"),
        DayOfWeek.SATURDAY to setOf("shanba", "saturday", "sat", "суббота", "сб"),
        DayOfWeek.SUNDAY to setOf("yakshanba", "sunday", "sun", "воскресенье", "вс"),
    )
    private val time = Regex("^(\\d{1,2})[:.](\\d{2})$")

    fun parse(input: String, now: LocalDate = LocalDate.now()): Parsed {
        var day: LocalDate? = null
        var minute: Int? = null
        var priority = 0
        var list: String? = null
        val kept = mutableListOf<String>()
        for (word in input.trim().split(' ').filter { it.isNotBlank() }) {
            val w = word.lowercase()
            val t = time.find(w)
            when {
                w in today -> day = now
                w in tomorrow -> day = now.plusDays(1)
                w in dayAfter -> day = now.plusDays(2)
                weekdays.entries.any { w in it.value } -> {
                    val target = weekdays.entries.first { w in it.value }.key
                    var d = now.plusDays(1)
                    while (d.dayOfWeek != target) d = d.plusDays(1)
                    day = d
                }
                t != null && t.groupValues[1].toInt() < 24 && t.groupValues[2].toInt() < 60 -> {
                    minute = t.groupValues[1].toInt() * 60 + t.groupValues[2].toInt()
                }
                w.length == 2 && w[0] == '!' && w[1] in '1'..'3' -> priority = w[1] - '0'
                w.length > 1 && w[0] == '#' -> list = word.substring(1)
                else -> kept += word
            }
        }
        if (minute != null && day == null) day = now
        return Parsed(kept.joinToString(" "), day?.toEpochDay(), minute, priority, list)
    }

    /** Next due date for a repeating task, counted from its current due date (or today). */
    fun next(repeat: Repeat, from: LocalDate): LocalDate = when (repeat) {
        Repeat.None -> from
        Repeat.Daily -> from.plusDays(1)
        Repeat.Weekly -> from.plusWeeks(1)
        Repeat.Monthly -> from.plusMonths(1)
        Repeat.Weekdays -> {
            var d = from.plusDays(1)
            while (d.dayOfWeek == DayOfWeek.SATURDAY || d.dayOfWeek == DayOfWeek.SUNDAY) d = d.plusDays(1)
            d
        }
    }
}
