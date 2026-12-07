package uz.gita.task_app.ui

import android.content.Context
import uz.gita.task_app.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

fun fmtTime(m: Int) = "%02d:%02d".format(m / 60, m % 60)

fun fmtDay(ctx: Context, day: Long): String {
    val today = LocalDate.now().toEpochDay()
    return when (day) {
        today -> ctx.getString(R.string.today)
        today + 1 -> ctx.getString(R.string.tomorrow)
        today - 1 -> ctx.getString(R.string.yesterday)
        else -> LocalDate.ofEpochDay(day).let { d ->
            if (d.year == LocalDate.now().year) d.format(DateTimeFormatter.ofPattern("d MMM")) else d.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
        }
    }
}
