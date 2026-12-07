package uz.gita.task_app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uz.gita.task_app.app
import uz.gita.task_app.data.QuickAdd
import uz.gita.task_app.data.Task
import uz.gita.task_app.data.TaskList
import java.time.LocalDate

sealed interface View {
    data object Today : View
    data object Upcoming : View
    data object All : View
    data object Done : View
    data class InList(val id: Long) : View
}

data class Section(val title: SectionTitle, val tasks: List<Task>)
enum class SectionTitle { Overdue, Today, Tomorrow, Later, Someday, Done, None }

data class TasksUi(
    val view: View = View.Today,
    val sections: List<Section> = emptyList(),
    val lists: List<TaskList> = emptyList(),
    val counts: Map<String, Int> = emptyMap(),
    val todayDone: Int = 0,
    val todayTotal: Int = 0,
)

class TasksViewModel(app: Application) : AndroidViewModel(app) {
    private val a = app.app
    private val view = MutableStateFlow<View>(View.Today)

    val ui: StateFlow<TasksUi> = combine(a.db.tasks().all(), a.db.lists().all(), view) { tasks, lists, v ->
        val today = LocalDate.now().toEpochDay()
        val open = tasks.filter { !it.done }
        val picked = when (v) {
            View.Today -> open.filter { it.dueDay != null && it.dueDay <= today }
            View.Upcoming -> open.filter { it.dueDay != null && it.dueDay > today }
            View.All -> open
            View.Done -> tasks.filter { it.done }.sortedByDescending { it.doneAt }
            is View.InList -> tasks.filter { it.listId == v.id && (!it.done || it.doneAt?.let { d -> System.currentTimeMillis() - d < 86_400_000 } == true) }
        }
        val sections = if (v == View.Done) listOf(Section(SectionTitle.None, picked)) else picked.groupBy {
            when {
                it.done -> SectionTitle.Done
                it.dueDay == null -> SectionTitle.Someday
                it.dueDay < today -> SectionTitle.Overdue
                it.dueDay == today -> SectionTitle.Today
                it.dueDay == today + 1 -> SectionTitle.Tomorrow
                else -> SectionTitle.Later
            }
        }.toSortedMap().map { (k, list) -> Section(k, list) }
        val doneToday = tasks.count { it.done && it.doneAt?.let { d -> LocalDate.ofEpochDay(today).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() <= d } == true }
        val dueToday = open.count { it.dueDay != null && it.dueDay <= today }
        TasksUi(
            v, sections, lists,
            counts = mapOf("today" to dueToday, "upcoming" to open.count { it.dueDay != null && it.dueDay > today }, "all" to open.size) +
                lists.associate { "l${it.id}" to open.count { t -> t.listId == it.id } },
            todayDone = doneToday, todayTotal = doneToday + dueToday,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TasksUi())

    fun show(v: View) { view.value = v }

    /** Quick add: parses dates, !priority and #list out of the text. */
    fun quickAdd(text: String) = viewModelScope.launch {
        if (text.isBlank()) return@launch
        val p = QuickAdd.parse(text)
        val v = view.value
        var listId = (v as? View.InList)?.id ?: 0L
        p.listName?.let { name ->
            val existing = ui.value.lists.firstOrNull { it.name.equals(name, ignoreCase = true) }
            listId = existing?.id ?: a.db.lists().insert(TaskList(name = name, color = ListColors[ui.value.lists.size % ListColors.size]))
        }
        val due = p.dueDay ?: if (v == View.Today) LocalDate.now().toEpochDay() else null
        a.save(Task(title = p.title.ifBlank { text.trim() }, dueDay = due, dueMinute = p.dueMinute, priority = p.priority, listId = listId))
    }

    fun toggle(t: Task) = viewModelScope.launch { a.toggle(t) }
    fun save(t: Task) = viewModelScope.launch { a.save(t) }
    fun delete(t: Task) = viewModelScope.launch { a.delete(t) }
    fun restore(t: Task) = viewModelScope.launch { a.save(t.copy(id = 0)) }
    fun clearDone() = viewModelScope.launch { a.db.tasks().clearDone() }
    fun addList(name: String, color: Int) = viewModelScope.launch { if (name.isNotBlank()) show(View.InList(a.db.lists().insert(TaskList(name = name.trim(), color = color)))) }
    fun deleteList(l: TaskList) = viewModelScope.launch { a.db.tasks().detachList(l.id); a.db.lists().delete(l); show(View.All) }
}
