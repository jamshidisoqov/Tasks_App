package uz.gita.task_app.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import uz.gita.task_app.R
import uz.gita.task_app.data.Repeat
import uz.gita.task_app.data.Sub
import uz.gita.task_app.data.Task
import uz.gita.task_app.data.TaskList
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskSheet(initial: Task, lists: List<TaskList>, onDismiss: () -> Unit, onSave: (Task) -> Unit, onDelete: (Task) -> Unit) {
    var t by remember { mutableStateOf(initial) }
    var newSub by remember { mutableStateOf("") }
    val ctx = LocalContext.current
    val today = LocalDate.now()
    // Saving on dismiss: editing feels instant, like Keep and TickTick.
    val close = { if (t.title.isNotBlank()) onSave(t) ; onDismiss() }
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Card) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp)) {
            val plain = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent, cursorColor = Tomato)
            TextField(t.title, { t = t.copy(title = it) }, Modifier.fillMaxWidth(), textStyle = MaterialTheme.typography.headlineMedium, colors = plain,
                placeholder = { Text(stringResource(R.string.task_title), style = MaterialTheme.typography.headlineMedium, color = Gray) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
            TextField(t.note, { t = t.copy(note = it) }, Modifier.fillMaxWidth(), colors = plain,
                placeholder = { Text(stringResource(R.string.add_note), color = Gray) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))

            Label(Icons.Rounded.CalendarMonth, stringResource(R.string.date))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Choice(stringResource(R.string.today), t.dueDay == today.toEpochDay()) { t = t.copy(dueDay = today.toEpochDay()) }
                Choice(stringResource(R.string.tomorrow), t.dueDay == today.toEpochDay() + 1) { t = t.copy(dueDay = today.toEpochDay() + 1) }
                Choice(stringResource(R.string.next_week), t.dueDay == today.toEpochDay() + 7) { t = t.copy(dueDay = today.toEpochDay() + 7) }
                val custom = t.dueDay?.takeIf { it !in listOf(today.toEpochDay(), today.toEpochDay() + 1, today.toEpochDay() + 7) }
                Choice(custom?.let { fmtDay(ctx, it) } ?: stringResource(R.string.pick), custom != null) {
                    val d = t.dueDay?.let(LocalDate::ofEpochDay) ?: today
                    DatePickerDialog(ctx, { _, y, m, day -> t = t.copy(dueDay = LocalDate.of(y, m + 1, day).toEpochDay()) }, d.year, d.monthValue - 1, d.dayOfMonth).show()
                }
                Choice(stringResource(R.string.no_date), t.dueDay == null) { t = t.copy(dueDay = null, dueMinute = null, repeat = Repeat.None) }
            }
            Label(Icons.Rounded.Alarm, stringResource(R.string.reminder))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Choice(t.dueMinute?.let(::fmtTime) ?: stringResource(R.string.set_time), t.dueMinute != null) {
                    val m = t.dueMinute ?: (9 * 60)
                    TimePickerDialog(ctx, { _, h, min -> t = t.copy(dueMinute = h * 60 + min, dueDay = t.dueDay ?: today.toEpochDay()) }, m / 60, m % 60, true).show()
                }
                if (t.dueMinute != null) Choice(stringResource(R.string.no_time), false) { t = t.copy(dueMinute = null) }
            }
            Label(Icons.Rounded.Flag, stringResource(R.string.priority))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 2, 3, 0).forEach { p ->
                    Choice(if (p == 0) stringResource(R.string.none) else "P$p", t.priority == p, PriorityColors[p]) { t = t.copy(priority = p) }
                }
            }
            Text(stringResource(R.string.repeat), Modifier.padding(top = 18.dp, bottom = 8.dp), style = MaterialTheme.typography.labelMedium, color = Gray)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val names = mapOf(Repeat.None to R.string.r_none, Repeat.Daily to R.string.r_daily, Repeat.Weekdays to R.string.r_weekdays, Repeat.Weekly to R.string.r_weekly, Repeat.Monthly to R.string.r_monthly)
                Repeat.entries.forEach { r -> Choice(stringResource(names.getValue(r)), t.repeat == r) { t = t.copy(repeat = r, dueDay = if (r != Repeat.None) t.dueDay ?: today.toEpochDay() else t.dueDay) } }
            }
            if (lists.isNotEmpty()) {
                Text(stringResource(R.string.list), Modifier.padding(top = 18.dp, bottom = 8.dp), style = MaterialTheme.typography.labelMedium, color = Gray)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Choice(stringResource(R.string.inbox), t.listId == 0L) { t = t.copy(listId = 0) }
                    lists.forEach { l -> Choice("# " + l.name, t.listId == l.id, Color(l.color)) { t = t.copy(listId = l.id) } }
                }
            }
            Text(stringResource(R.string.subtasks), Modifier.padding(top = 18.dp, bottom = 4.dp), style = MaterialTheme.typography.labelMedium, color = Gray)
            t.subtasks.forEachIndexed { i, sub ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton({ t = t.copy(subtasks = t.subtasks.mapIndexed { j, s -> if (j == i) s.copy(done = !s.done) else s }) }) {
                        Icon(if (sub.done) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank, null, tint = if (sub.done) Leaf else Gray)
                    }
                    Text(sub.text, Modifier.weight(1f), textDecoration = if (sub.done) TextDecoration.LineThrough else null, color = if (sub.done) Gray else Navy)
                    IconButton({ t = t.copy(subtasks = t.subtasks.filterIndexed { j, _ -> j != i }) }) { Icon(Icons.Rounded.Close, null, Modifier.size(18.dp), tint = Gray) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Add, null, Modifier.padding(12.dp), tint = Tomato)
                TextField(newSub, { newSub = it }, Modifier.weight(1f), colors = plain, singleLine = true,
                    placeholder = { Text(stringResource(R.string.add_subtask), color = Gray) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (newSub.isNotBlank()) { t = t.copy(subtasks = t.subtasks + Sub(newSub.trim())); newSub = "" } }))
            }
            if (initial.id != 0L) {
                Spacer(Modifier.height(10.dp))
                Row(Modifier.clip(RoundedCornerShape(12.dp)).clickable { onDelete(initial); onDismiss() }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.DeleteOutline, null, tint = Color(0xFFE5484D))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.delete), color = Color(0xFFE5484D))
                }
            }
        }
    }
}

@Composable
private fun Label(icon: ImageVector, text: String) {
    Row(Modifier.padding(top = 18.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(16.dp), tint = Gray)
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = Gray)
    }
}

@Composable
private fun Choice(text: String, selected: Boolean, color: Color = Tomato, onClick: () -> Unit) {
    Text(
        text,
        Modifier.clip(CircleShape).background(if (selected) color else Bg).border(1.dp, if (selected) color else Hair, CircleShape)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        color = if (selected) Color.White else Navy, style = MaterialTheme.typography.labelLarge,
    )
}
