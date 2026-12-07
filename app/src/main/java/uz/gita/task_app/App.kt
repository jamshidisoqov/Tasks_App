package uz.gita.task_app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import uz.gita.task_app.data.QuickAdd
import uz.gita.task_app.data.RejaDb
import uz.gita.task_app.data.Repeat
import uz.gita.task_app.data.Task
import uz.gita.task_app.remind.Reminders
import java.time.LocalDate

class App : Application() {
    val db by lazy { RejaDb.create(this) }
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(Reminders.CHANNEL, getString(R.string.channel_reminders), NotificationManager.IMPORTANCE_HIGH),
            )
        }
    }

    suspend fun save(t: Task): Long {
        val id = if (t.id == 0L) db.tasks().insert(t) else { db.tasks().update(t); t.id }
        Reminders.schedule(this, t.copy(id = id))
        return id
    }

    /** Completes a task; a repeating one moves to its next date instead of disappearing. */
    suspend fun toggle(t: Task) {
        if (!t.done && t.repeat != Repeat.None) {
            val from = t.dueDay?.let(LocalDate::ofEpochDay) ?: LocalDate.now()
            save(t.copy(dueDay = QuickAdd.next(t.repeat, from).toEpochDay(), subtasks = t.subtasks.map { it.copy(done = false) }))
            db.tasks().insert(t.copy(id = 0, done = true, doneAt = System.currentTimeMillis(), repeat = Repeat.None))
            return
        }
        val next = t.copy(done = !t.done, doneAt = if (!t.done) System.currentTimeMillis() else null)
        db.tasks().update(next)
        if (next.done) Reminders.cancel(this, t.id) else Reminders.schedule(this, next)
    }

    suspend fun delete(t: Task) { Reminders.cancel(this, t.id); db.tasks().delete(t) }

    fun completeFromNotification(id: Long) = scope.launch { db.tasks().get(id)?.takeIf { !it.done }?.let { toggle(it) } }
}

val Context.app get() = applicationContext as App
