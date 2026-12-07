package uz.gita.task_app.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import uz.gita.task_app.R
import uz.gita.task_app.data.QuickAdd
import uz.gita.task_app.data.Repeat
import uz.gita.task_app.data.Task
import uz.gita.task_app.data.TaskList
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun TasksScreen(vm: TasksViewModel, snackbar: SnackbarHostState, onOpen: (Task) -> Unit) {
    val s by vm.ui.collectAsState()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var newList by remember { mutableStateOf(false) }
    var deletingList by remember { mutableStateOf<TaskList?>(null) }

    Column(Modifier.fillMaxSize().background(Bg)) {
        Header(s)
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { ViewChip(stringResource(R.string.v_today), s.counts["today"], s.view == View.Today, Tomato) { vm.show(View.Today) } }
            item { ViewChip(stringResource(R.string.v_upcoming), s.counts["upcoming"], s.view == View.Upcoming, Navy) { vm.show(View.Upcoming) } }
            item { ViewChip(stringResource(R.string.v_all), s.counts["all"], s.view == View.All, Navy) { vm.show(View.All) } }
            items(s.lists, key = { it.id }) { l ->
                val v = View.InList(l.id)
                Box(Modifier.clip(CircleShape)) {
                    ViewChip("# " + l.name, s.counts["l${l.id}"], s.view == v, Color(l.color), onLong = { deletingList = l }) { vm.show(v) }
                }
            }
            item {
                Box(Modifier.size(38.dp).clip(CircleShape).border(1.dp, Hair, CircleShape).clickable { newList = true }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, null, Modifier.size(18.dp), tint = Gray)
                }
            }
            item { ViewChip(stringResource(R.string.v_done), null, s.view == View.Done, Leaf) { vm.show(View.Done) } }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
            if (s.sections.all { it.tasks.isEmpty() }) item { EmptyTasks(s.view) }
            s.sections.forEach { sec ->
                if (sec.title != SectionTitle.None) item(key = "h" + sec.title) {
                    Text(
                        sectionName(sec.title).uppercase(), Modifier.padding(top = 14.dp, bottom = 6.dp, start = 4.dp),
                        style = MaterialTheme.typography.labelMedium, color = if (sec.title == SectionTitle.Overdue) Color(0xFFE5484D) else Gray,
                    )
                }
                items(sec.tasks, key = { it.id }) { t ->
                    SwipeRow(t, s.lists.firstOrNull { it.id == t.listId }, onToggle = { vm.toggle(t) }, onOpen = { onOpen(t) }, onDelete = {
                        vm.delete(t)
                        scope.launch {
                            if (snackbar.showSnackbar(ctx.getString(R.string.deleted), ctx.getString(R.string.undo), withDismissAction = true) == SnackbarResult.ActionPerformed) vm.restore(t)
                        }
                    })
                }
            }
            if (s.view == View.Done && s.sections.any { it.tasks.isNotEmpty() }) item {
                TextButton(vm::clearDone, Modifier.fillMaxWidth()) { Text(stringResource(R.string.clear_done), color = Gray) }
            }
        }
        if (s.view != View.Done) QuickAddBar(vm::quickAdd)
    }
    if (newList) NewListDialog(onDismiss = { newList = false }) { n, c -> vm.addList(n, c); newList = false }
    deletingList?.let { l ->
        AlertDialog(
            onDismissRequest = { deletingList = null }, containerColor = Card,
            title = { Text(stringResource(R.string.delete_list_q, l.name)) },
            text = { Text(stringResource(R.string.delete_list_body)) },
            confirmButton = { TextButton({ vm.deleteList(l); deletingList = null }) { Text(stringResource(R.string.delete), color = Tomato) } },
            dismissButton = { TextButton({ deletingList = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun sectionName(t: SectionTitle) = stringResource(
    when (t) {
        SectionTitle.Overdue -> R.string.s_overdue; SectionTitle.Today -> R.string.today; SectionTitle.Tomorrow -> R.string.tomorrow
        SectionTitle.Later -> R.string.s_later; SectionTitle.Someday -> R.string.s_someday; SectionTitle.Done -> R.string.v_done
        SectionTitle.None -> R.string.v_done
    },
)

@Composable
private fun Header(s: TasksUi) {
    val hour = LocalTime.now().hour
    val greet = stringResource(if (hour < 12) R.string.good_morning else if (hour < 18) R.string.good_afternoon else R.string.good_evening)
    val progress by animateFloatAsState(if (s.todayTotal == 0) 0f else s.todayDone / s.todayTotal.toFloat(), label = "p")
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM")).replaceFirstChar { it.uppercase() }, color = Gray, style = MaterialTheme.typography.labelLarge)
            Text(greet, style = MaterialTheme.typography.displaySmall)
        }
        Box(Modifier.size(58.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                drawArc(Hair, 0f, 360f, false, style = Stroke(6.dp.toPx()))
                drawArc(Tomato, -90f, 360f * progress, false, style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
            }
            Text("${s.todayDone}/${s.todayTotal}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ViewChip(text: String, count: Int?, selected: Boolean, color: Color, onLong: (() -> Unit)? = null, onClick: () -> Unit) {
    Row(
        Modifier.clip(CircleShape).background(if (selected) color else Card).border(1.dp, if (selected) color else Hair, CircleShape)
            .combinedClickable(onClick = onClick, onLongClick = onLong).padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, color = if (selected) Color.White else Navy, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        if (count != null && count > 0) {
            Spacer(Modifier.width(6.dp))
            Text("$count", color = if (selected) Color.White.copy(alpha = 0.8f) else Gray, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeRow(t: Task, list: TaskList?, onToggle: () -> Unit, onOpen: () -> Unit, onDelete: () -> Unit) {
    val state = rememberSwipeToDismissBoxState(confirmValueChange = {
        when (it) {
            SwipeToDismissBoxValue.EndToStart -> { onDelete(); true }
            SwipeToDismissBoxValue.StartToEnd -> { onToggle(); false }
            else -> false
        }
    })
    SwipeToDismissBox(
        state, modifier = Modifier.padding(vertical = 4.dp),
        backgroundContent = {
            val toDone = state.dismissDirection == SwipeToDismissBoxValue.StartToEnd
            Box(
                Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)).background(if (toDone) Leaf else Color(0xFFE5484D)).padding(horizontal = 20.dp),
                contentAlignment = if (toDone) Alignment.CenterStart else Alignment.CenterEnd,
            ) { Icon(if (toDone) Icons.Rounded.Check else Icons.Rounded.DeleteOutline, null, tint = Color.White) }
        },
    ) { TaskRow(t, list, onToggle, onOpen) }
}

@Composable
private fun TaskRow(t: Task, list: TaskList?, onToggle: () -> Unit, onOpen: () -> Unit) {
    val ctx = LocalContext.current
    val today = LocalDate.now().toEpochDay()
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card).clickable(onClick = onOpen).padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val pc = PriorityColors[t.priority]
        Box(
            Modifier.size(24.dp).clip(CircleShape).background(if (t.done) pc else pc.copy(alpha = if (t.priority > 0) 0.1f else 0f))
                .border(2.dp, pc, CircleShape).clickable(onClick = onToggle),
            contentAlignment = Alignment.Center,
        ) { if (t.done) Icon(Icons.Rounded.Check, null, Modifier.size(16.dp), tint = Color.White) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).animateContentSize()) {
            Text(
                t.title, style = MaterialTheme.typography.titleMedium, color = if (t.done) Gray else Navy,
                textDecoration = if (t.done) TextDecoration.LineThrough else null, maxLines = 2,
            )
            val meta = buildList {
                t.dueDay?.let { add(Triple(Icons.Rounded.WbSunny, fmtDay(ctx, it) + (t.dueMinute?.let { m -> " " + fmtTime(m) } ?: ""), if (it < today && !t.done) Color(0xFFE5484D) else Gray)) }
                if (t.repeat != Repeat.None) add(Triple(Icons.Rounded.Repeat, "", Gray))
                if (t.subtasks.isNotEmpty()) add(Triple(Icons.Rounded.Checklist, "${t.subtasks.count { it.done }}/${t.subtasks.size}", Gray))
                list?.let { add(Triple(Icons.Rounded.Tag, it.name, Color(it.color))) }
            }
            if (meta.isNotEmpty()) Row(Modifier.padding(top = 3.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                meta.forEach { (icon, text, color) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, null, Modifier.size(13.dp), tint = color)
                        if (text.isNotEmpty()) Text(" $text", style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1)
                    }
                }
            }
        }
        if (t.dueMinute != null && !t.done) Icon(Icons.Rounded.Alarm, null, Modifier.size(16.dp), tint = Gray)
        if (t.priority in 1..3 && !t.done) Icon(Icons.Rounded.Flag, null, Modifier.size(16.dp), tint = PriorityColors[t.priority])
    }
}

@Composable
private fun EmptyTasks(v: View) {
    Column(Modifier.fillMaxWidth().padding(top = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(if (v == View.Today) "🎉" else "🌿", style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(if (v == View.Today) R.string.empty_today else R.string.empty_tasks), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.quick_hint), color = Gray, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 32.dp, vertical = 6.dp))
    }
}

@Composable
private fun QuickAddBar(onAdd: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val parsed = remember(text) { if (text.isBlank()) null else QuickAdd.parse(text) }
    val ctx = LocalContext.current
    Column(Modifier.fillMaxWidth().background(Card).imePadding().padding(horizontal = 12.dp, vertical = 8.dp)) {
        // Live preview of what the parser understood.
        if (parsed != null && (parsed.dueDay != null || parsed.priority > 0 || parsed.listName != null)) {
            Row(Modifier.padding(start = 6.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                parsed.dueDay?.let { Tag(fmtDay(ctx, it) + (parsed.dueMinute?.let { m -> " " + fmtTime(m) } ?: ""), Tomato) }
                if (parsed.priority > 0) Tag("P${parsed.priority}", PriorityColors[parsed.priority])
                parsed.listName?.let { Tag("#$it", Navy) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextField(
                text, { text = it }, Modifier.weight(1f),
                placeholder = { Text(stringResource(R.string.quick_placeholder), color = Gray) },
                singleLine = true, shape = RoundedCornerShape(16.dp),
                colors = TextFieldDefaults.colors(focusedContainerColor = Bg, unfocusedContainerColor = Bg, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent, cursorColor = Tomato),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onAdd(text); text = "" }),
            )
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(if (text.isBlank()) Hair else Tomato).clickable(enabled = text.isNotBlank()) { onAdd(text); text = "" },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.AutoMirrored.Rounded.Send, null, tint = Color.White) }
        }
    }
}

@Composable
fun Tag(text: String, color: Color) {
    Text(text, Modifier.clip(RoundedCornerShape(8.dp)).background(color.copy(alpha = 0.12f)).padding(horizontal = 8.dp, vertical = 3.dp), color = color, style = MaterialTheme.typography.labelMedium)
}

@Composable
fun NewListDialog(onDismiss: () -> Unit, onDone: (String, Int) -> Unit) {
    var name by remember { mutableStateOf("") }
    var color by remember { mutableStateOf(ListColors[1]) }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = Card,
        title = { Text(stringResource(R.string.new_list)) },
        text = {
            Column {
                OutlinedTextField(name, { name = it.take(24) }, singleLine = true, placeholder = { Text(stringResource(R.string.list_name)) },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Tomato), shape = RoundedCornerShape(14.dp))
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ListColors.forEach { c ->
                        Box(Modifier.size(28.dp).clip(CircleShape).background(Color(c)).border(if (c == color) 3.dp else 0.dp, Navy.copy(alpha = 0.4f), CircleShape).clickable { color = c })
                    }
                }
            }
        },
        confirmButton = { TextButton({ onDone(name, color) }, enabled = name.isNotBlank()) { Text(stringResource(R.string.create), color = Tomato) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

