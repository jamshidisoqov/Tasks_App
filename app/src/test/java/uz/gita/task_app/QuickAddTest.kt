package uz.gita.task_app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import uz.gita.task_app.data.QuickAdd
import uz.gita.task_app.data.Repeat
import java.time.LocalDate

class QuickAddTest {
    private val now = LocalDate.of(2026, 12, 7) // a Monday

    @Test fun parsesUzbekTomorrowTimePriorityAndList() {
        val p = QuickAdd.parse("Hisobot topshirish ertaga 9:30 !1 #ish", now)
        assertEquals("Hisobot topshirish", p.title)
        assertEquals(now.plusDays(1).toEpochDay(), p.dueDay)
        assertEquals(9 * 60 + 30, p.dueMinute)
        assertEquals(1, p.priority)
        assertEquals("ish", p.listName)
    }

    @Test fun timeAloneMeansToday() {
        val p = QuickAdd.parse("Call mom 18:00", now)
        assertEquals(now.toEpochDay(), p.dueDay)
        assertEquals(18 * 60, p.dueMinute)
    }

    @Test fun weekdayIsNextOccurrence() {
        assertEquals(LocalDate.of(2026, 12, 11).toEpochDay(), QuickAdd.parse("sport juma", now).dueDay)
        assertEquals(LocalDate.of(2026, 12, 14).toEpochDay(), QuickAdd.parse("встреча понедельник", now).dueDay)
    }

    @Test fun plainTextHasNoDate() {
        val p = QuickAdd.parse("Buy milk", now)
        assertNull(p.dueDay); assertEquals(0, p.priority)
    }

    @Test fun weekdaysRepeatSkipsWeekend() {
        assertEquals(LocalDate.of(2026, 12, 14), QuickAdd.next(Repeat.Weekdays, LocalDate.of(2026, 12, 11)))
        assertEquals(LocalDate.of(2027, 1, 7), QuickAdd.next(Repeat.Monthly, now))
    }
}
