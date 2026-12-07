package uz.gita.task_app.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import uz.gita.task_app.R
import uz.gita.task_app.app
import uz.gita.task_app.data.Note
import java.text.DateFormat
import java.util.Date

@Composable
fun NotesScreen(onOpen: (Long) -> Unit) {
    val ctx = LocalContext.current
    val notes by ctx.app.db.notes().all().collectAsState(emptyList())
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(notes, query) {
        if (query.isBlank()) notes else notes.filter { it.title.contains(query, true) || it.body.contains(query, true) }
    }
    Box(Modifier.fillMaxSize().background(Bg)) {
        LazyVerticalStaggeredGrid(
            StaggeredGridCells.Fixed(2), Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalItemSpacing = 10.dp,
        ) {
            item(span = StaggeredGridItemSpan.FullLine) {
                Column(Modifier.statusBarsPadding().padding(top = 14.dp, start = 6.dp, end = 6.dp)) {
                    Text(stringResource(R.string.tab_notes), style = MaterialTheme.typography.displaySmall)
                    Spacer(Modifier.height(12.dp))
                    TextField(
                        query, { query = it }, Modifier.fillMaxWidth(), singleLine = true, shape = CircleShape,
                        leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Gray) },
                        placeholder = { Text(stringResource(R.string.search_notes), color = Gray) },
                        colors = TextFieldDefaults.colors(focusedContainerColor = Card, unfocusedContainerColor = Card, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent, cursorColor = Tomato),
                    )
                    Spacer(Modifier.height(6.dp))
                }
            }
            if (shown.isEmpty()) item(span = StaggeredGridItemSpan.FullLine) {
                Column(Modifier.fillMaxWidth().padding(top = 60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("📝", style = MaterialTheme.typography.displaySmall)
                    Text(stringResource(if (query.isBlank()) R.string.empty_notes else R.string.nothing_found), color = Gray)
                }
            }
            items(shown, key = { it.id }) { n -> NoteCard(n) { onOpen(n.id) } }
        }
        FloatingActionButton({ onOpen(0) }, Modifier.align(Alignment.BottomEnd).padding(18.dp), containerColor = Tomato, contentColor = Color.White, shape = RoundedCornerShape(20.dp)) {
            Icon(Icons.Rounded.Add, null)
        }
    }
}

@Composable
private fun NoteCard(n: Note, onClick: () -> Unit) {
    val bg = NoteColors[n.color.coerceIn(0, NoteColors.lastIndex)]
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(bg).border(1.dp, if (n.color == 0) Hair else Color.Transparent, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick).padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            if (n.title.isNotBlank()) Text(n.title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            else Spacer(Modifier.weight(1f))
            if (n.pinned) Icon(Icons.Rounded.PushPin, null, Modifier.size(16.dp), tint = Tomato)
        }
        if (n.body.isNotBlank()) Text(n.body, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium, color = Navy.copy(alpha = 0.8f), maxLines = 10, overflow = TextOverflow.Ellipsis)
        Text(DateFormat.getDateInstance(DateFormat.SHORT).format(Date(n.updatedAt)), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelMedium, color = Gray)
    }
}

@Composable
fun NoteEditor(id: Long, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val dao = ctx.app.db.notes()
    val scope = rememberCoroutineScope()
    var note by remember { mutableStateOf<Note?>(null) }
    LaunchedEffect(id) { note = if (id == 0L) Note() else dao.get(id) ?: Note() }
    val current by rememberUpdatedState(note)
    var savedId by remember { mutableStateOf(id) }
    // Autosave whenever we leave; empty notes are dropped.
    fun persist() {
        val n = current ?: return
        ctx.app.scope.launch {
            if (n.title.isBlank() && n.body.isBlank()) { if (savedId != 0L) dao.get(savedId)?.let { dao.delete(it) }; return@launch }
            savedId = dao.upsert(n.copy(id = savedId, updatedAt = System.currentTimeMillis()))
        }
    }
    // Hide the keyboard on the way out, or it stays up over the notes grid.
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    DisposableEffect(Unit) { onDispose { keyboard?.hide(); persist() } }
    BackHandler { keyboard?.hide(); onClose() }
    val n = note ?: return
    val bg = NoteColors[n.color.coerceIn(0, NoteColors.lastIndex)]
    Column(Modifier.fillMaxSize().background(bg).imePadding()) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClose) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null) }
            Spacer(Modifier.weight(1f))
            IconButton({ note = n.copy(pinned = !n.pinned) }) { Icon(if (n.pinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin, null, tint = if (n.pinned) Tomato else Navy) }
            IconButton({
                ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, listOf(n.title, n.body).filter { it.isNotBlank() }.joinToString("\n\n")), null))
            }) { Icon(Icons.Rounded.Share, null) }
            IconButton({ note = Note(); scope.launch { if (savedId != 0L) dao.get(savedId)?.let { dao.delete(it) }; savedId = 0; onClose() } }) { Icon(Icons.Rounded.DeleteOutline, null) }
        }
        val plain = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent, cursorColor = Tomato)
        TextField(n.title, { note = n.copy(title = it) }, Modifier.fillMaxWidth().padding(horizontal = 8.dp), textStyle = MaterialTheme.typography.headlineMedium, colors = plain,
            placeholder = { Text(stringResource(R.string.note_title), style = MaterialTheme.typography.headlineMedium, color = Gray) },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
        TextField(n.body, { note = n.copy(body = it) }, Modifier.fillMaxWidth().weight(1f).padding(horizontal = 8.dp), textStyle = MaterialTheme.typography.bodyLarge, colors = plain,
            placeholder = { Text(stringResource(R.string.note_body), color = Gray) },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
        LazyRow(Modifier.navigationBarsPadding().padding(vertical = 10.dp), contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(NoteColors.indices.toList()) { i ->
                Box(Modifier.size(34.dp).clip(CircleShape).background(NoteColors[i]).border(if (i == n.color) 3.dp else 1.dp, if (i == n.color) Tomato else Hair, CircleShape).clickable { note = n.copy(color = i) })
            }
        }
    }
}

