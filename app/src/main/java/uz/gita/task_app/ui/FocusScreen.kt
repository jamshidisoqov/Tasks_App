package uz.gita.task_app.ui

import android.app.Application
import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.gita.task_app.R
import uz.gita.task_app.ads.Ads
import uz.gita.task_app.ads.findActivity
import uz.gita.task_app.app
import uz.gita.task_app.data.Focus
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

enum class Phase(val minutes: Int) { Focus(25), Short(5), Long(15) }

data class FocusUi(
    val phase: Phase = Phase.Focus,
    val leftMs: Long = Phase.Focus.minutes * 60_000L,
    val running: Boolean = false,
    val round: Int = 0,
    val todayMinutes: Int = 0,
    val week: List<Pair<String, Int>> = emptyList(),
    val weekTasks: List<Int> = emptyList(),
)

class FocusViewModel(app: Application) : AndroidViewModel(app) {
    private val a = app.app
    private val timer = MutableStateFlow(FocusUi())
    private var job: Job? = null
    private val from = LocalDate.now().minusDays(6)

    val ui: StateFlow<FocusUi> = combine(timer, a.db.focus().since(from.toEpochDay()), a.db.tasks().all()) { t, focus, tasks ->
        val days = (0..6).map { from.plusDays(it.toLong()) }
        val zone = java.time.ZoneId.systemDefault()
        t.copy(
            todayMinutes = focus.filter { it.day == LocalDate.now().toEpochDay() }.sumOf { it.minutes },
            week = days.map { d -> d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()) to focus.filter { it.day == d.toEpochDay() }.sumOf { it.minutes } },
            weekTasks = days.map { d -> tasks.count { it.done && it.doneAt != null && java.time.Instant.ofEpochMilli(it.doneAt).atZone(zone).toLocalDate() == d } },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FocusUi())

    fun toggle() = if (timer.value.running) pause() else start()

    private fun start() {
        val endAt = SystemClock.elapsedRealtime() + timer.value.leftMs
        timer.update { it.copy(running = true) }
        job = viewModelScope.launch {
            while (true) {
                val left = endAt - SystemClock.elapsedRealtime()
                if (left <= 0) { finish(); break }
                timer.update { it.copy(leftMs = left) }
                delay(250)
            }
        }
    }

    private fun pause() { job?.cancel(); timer.update { it.copy(running = false) } }

    fun reset() { job?.cancel(); timer.update { it.copy(running = false, leftMs = it.phase.minutes * 60_000L) } }

    fun skip() { job?.cancel(); advance(counted = false) }

    private fun finish() {
        val s = timer.value
        if (s.phase == Phase.Focus) viewModelScope.launch { a.db.focus().insert(Focus(day = LocalDate.now().toEpochDay(), minutes = s.phase.minutes)) }
        chime()
        advance(counted = true)
    }

    // Short sound + buzz so the end of a round is noticed with the screen off or pocketed.
    private fun chime() {
        runCatching {
            val uri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
            android.media.RingtoneManager.getRingtone(a, uri)?.play()
        }
        runCatching {
            val effect = android.os.VibrationEffect.createWaveform(longArrayOf(0, 250, 150, 250), -1)
            if (android.os.Build.VERSION.SDK_INT >= 31) {
                (a.getSystemService(android.os.VibratorManager::class.java)).defaultVibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                (a.getSystemService(android.content.Context.VIBRATOR_SERVICE) as android.os.Vibrator).vibrate(effect)
            }
        }
    }

    private fun advance(counted: Boolean) = timer.update { s ->
        val round = if (s.phase == Phase.Focus && counted) s.round + 1 else s.round
        val next = when (s.phase) { Phase.Focus -> if (round > 0 && round % 4 == 0) Phase.Long else Phase.Short; else -> Phase.Focus }
        s.copy(phase = next, leftMs = next.minutes * 60_000L, running = false, round = round)
    }
}

@Composable
fun FocusScreen(vm: FocusViewModel) {
    val s by vm.ui.collectAsState()
    val ctx = LocalContext.current
    val total = s.phase.minutes * 60_000f
    val progress by animateFloatAsState(1f - s.leftMs / total, label = "p")
    val accent = if (s.phase == Phase.Focus) Tomato else Leaf
    Column(Modifier.fillMaxSize().background(Bg).statusBarsPadding().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.tab_focus), style = MaterialTheme.typography.displaySmall, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Phase.entries.forEach { p ->
                val sel = p == s.phase
                Text(
                    stringResource(when (p) { Phase.Focus -> R.string.ph_focus; Phase.Short -> R.string.ph_short; Phase.Long -> R.string.ph_long }),
                    Modifier.clip(CircleShape).background(if (sel) accent.copy(alpha = 0.15f) else Color.Transparent).padding(horizontal = 14.dp, vertical = 7.dp),
                    color = if (sel) accent else Gray, style = MaterialTheme.typography.labelLarge,
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Box(Modifier.size(250.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                drawArc(Hair, 0f, 360f, false, style = Stroke(14.dp.toPx()))
                drawArc(accent, -90f, 360f * progress, false, style = Stroke(14.dp.toPx(), cap = StrokeCap.Round))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val sec = (s.leftMs + 999) / 1000
                Text("%02d:%02d".format(sec / 60, sec % 60), fontSize = 56.sp, fontWeight = FontWeight.Black)
                Text(stringResource(R.string.round_n, s.round % 4 + if (s.phase == Phase.Focus) 1 else 0), color = Gray)
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            IconButton(vm::reset) { Icon(Icons.Rounded.Refresh, null, tint = Gray) }
            Box(Modifier.size(76.dp).clip(CircleShape).background(accent).clickable(onClick = vm::toggle), contentAlignment = Alignment.Center) {
                Icon(if (s.running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, Modifier.size(40.dp), tint = Color.White)
            }
            IconButton({ Ads.onBreak(ctx.findActivity()) { vm.skip() } }) { Icon(Icons.Rounded.SkipNext, null, tint = Gray) }
        }
        Spacer(Modifier.weight(1f))
        // Weekly stats card: focus minutes as bars, finished tasks as numbers.
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Card).padding(16.dp)) {
            Row {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.today_focus), color = Gray, style = MaterialTheme.typography.labelMedium)
                    Text(stringResource(R.string.minutes_n, s.todayMinutes), style = MaterialTheme.typography.titleLarge)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(stringResource(R.string.week_done), color = Gray, style = MaterialTheme.typography.labelMedium)
                    Text("${s.weekTasks.sum()}", style = MaterialTheme.typography.titleLarge, color = Leaf)
                }
            }
            Spacer(Modifier.height(12.dp))
            val max = (s.week.maxOfOrNull { it.second } ?: 0).coerceAtLeast(25)
            Row(Modifier.fillMaxWidth().height(90.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                s.week.forEachIndexed { i, (label, min) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxHeight(), verticalArrangement = Arrangement.Bottom) {
                        Text("${s.weekTasks.getOrNull(i) ?: 0}", style = MaterialTheme.typography.labelMedium, color = Leaf)
                        Box(Modifier.width(22.dp).height((4 + 56f * min / max).dp).clip(RoundedCornerShape(6.dp)).background(if (i == 6) Tomato else Tomato.copy(alpha = 0.35f)))
                        Text(label, style = MaterialTheme.typography.labelMedium, color = Gray)
                    }
                }
            }
        }
    }
}
