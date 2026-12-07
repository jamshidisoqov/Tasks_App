package uz.gita.task_app.remind

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import uz.gita.task_app.MainActivity
import uz.gita.task_app.R
import uz.gita.task_app.app
import uz.gita.task_app.data.Task
import java.time.LocalDate
import java.time.ZoneId

/** Inexact alarms (no special permission needed) that post a notification at the task's time. */
object Reminders {
    const val CHANNEL = "reminders"
    private const val EXTRA_ID = "id"
    private const val EXTRA_TITLE = "title"
    const val ACTION_DONE = "uz.gita.task_app.DONE"

    fun schedule(ctx: Context, t: Task) {
        cancel(ctx, t.id)
        val day = t.dueDay ?: return
        val minute = t.dueMinute ?: return
        if (t.done) return
        val at = LocalDate.ofEpochDay(day).atStartOfDay(ZoneId.systemDefault()).plusMinutes(minute.toLong()).toInstant().toEpochMilli()
        if (at < System.currentTimeMillis()) return
        val am = ctx.getSystemService(AlarmManager::class.java)
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(ctx, t.id, t.title))
    }

    fun cancel(ctx: Context, id: Long) {
        ctx.getSystemService(AlarmManager::class.java).cancel(pending(ctx, id, ""))
    }

    private fun pending(ctx: Context, id: Long, title: String) = PendingIntent.getBroadcast(
        ctx, id.toInt(),
        Intent(ctx, ReminderReceiver::class.java).putExtra(EXTRA_ID, id).putExtra(EXTRA_TITLE, title),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun notify(ctx: Context, id: Long, title: String) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val open = PendingIntent.getActivity(ctx, id.toInt(), Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE)
        val done = PendingIntent.getBroadcast(ctx, id.toInt() + 1_000_000, Intent(ctx, ReminderReceiver::class.java).setAction(ACTION_DONE).putExtra(EXTRA_ID, id), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle(title)
            .setContentText(ctx.getString(R.string.reminder_text))
            .setContentIntent(open).setAutoCancel(true)
            .addAction(0, ctx.getString(R.string.mark_done), done)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        NotificationManagerCompat.from(ctx).notify(id.toInt(), n)
    }

    fun id(i: Intent) = i.getLongExtra(EXTRA_ID, 0)
    fun title(i: Intent) = i.getStringExtra(EXTRA_TITLE).orEmpty()
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val id = Reminders.id(intent)
        if (intent.action == Reminders.ACTION_DONE) {
            NotificationManagerCompat.from(ctx).cancel(id.toInt())
            ctx.app.completeFromNotification(id)
        } else Reminders.notify(ctx, id, Reminders.title(intent))
    }
}

/** Alarms are cleared on reboot, so put them back. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        ctx.app.scope.launch {
            try { ctx.app.db.tasks().withReminders().forEach { Reminders.schedule(ctx, it) } } finally { pending.finish() }
        }
    }
}
