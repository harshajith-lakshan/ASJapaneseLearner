package com.nihongoforge.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.concurrent.TimeUnit

/** Message for the daily reminder, or null when today's goal is already reached. */
fun reminderText(p: Profile, d: Long): String? {
    val studied = p.lastDay == d
    if (studied && p.todayXp >= DAILY_GOAL_XP) return null
    return when {
        studied -> "Only ${DAILY_GOAL_XP - p.todayXp} XP left to reach today's goal!"
        p.streak > 0 && p.lastDay == d - 1 -> "Keep your ${p.streak}-day streak alive. Study today!"
        else -> "Time for your daily Japanese lesson. 今日も頑張ろう!"
    }
}

object Reminder {
    private const val NAME = "daily_reminder"
    private const val CHANNEL = "reminders"
    private fun prefs(c: Context) = c.getSharedPreferences("reminder", Context.MODE_PRIVATE)
    fun enabled(c: Context) = prefs(c).getBoolean("on", false)
    fun hour(c: Context) = prefs(c).getInt("h", 19)
    fun minute(c: Context) = prefs(c).getInt("m", 0)

    fun save(c: Context, on: Boolean, h: Int, m: Int) {
        prefs(c).edit().putBoolean("on", on).putInt("h", h).putInt("m", m).apply()
        if (on) schedule(c, h, m) else WorkManager.getInstance(c).cancelUniqueWork(NAME)
    }

    private fun schedule(c: Context, h: Int, m: Int) {
        val now = Calendar.getInstance()
        val t = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, m); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        val req = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(t.timeInMillis - now.timeInMillis, TimeUnit.MILLISECONDS).build()
        WorkManager.getInstance(c).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
    }

    fun notify(c: Context, text: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Learning reminders", NotificationManager.IMPORTANCE_DEFAULT))
        val pi = c.packageManager.getLaunchIntentForPackage(c.packageName)?.let { PendingIntent.getActivity(c, 0, it, PendingIntent.FLAG_IMMUTABLE) }
        val n = NotificationCompat.Builder(c, CHANNEL).setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("AS Japanese Learner").setContentText(text).setContentIntent(pi).setAutoCancel(true).build()
        nm.notify(1, n)
    }
}

class ReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val c = applicationContext
        if (!Reminder.enabled(c)) return Result.success()
        val p = Db.get(c).profiles().first().firstOrNull() ?: return Result.success()
        reminderText(p, today())?.let { Reminder.notify(c, it) }
        return Result.success()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderSection() {
    val ctx = LocalContext.current
    var on by remember { mutableStateOf(Reminder.enabled(ctx)) }
    var h by remember { mutableIntStateOf(Reminder.hour(ctx)) }
    var m by remember { mutableIntStateOf(Reminder.minute(ctx)) }
    var picker by remember { mutableStateOf(false) }
    var denied by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) { on = true; denied = false; Reminder.save(ctx, true, h, m) } else denied = true
    }
    fun enable() {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        else { on = true; Reminder.save(ctx, true, h, m) }
    }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Daily reminder", Modifier.weight(1f))
        Switch(on, { if (it) enable() else { on = false; Reminder.save(ctx, false, h, m) } })
    }
    if (on) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton({ picker = true }) { Text("Time: %02d:%02d".format(h, m)) }
        OutlinedButton({ Reminder.notify(ctx, "Test: your reminders are working!") }) { Text("Send test") }
    }
    if (denied) Text("Notifications are blocked. Allow them in your phone's app settings.", color = MaterialTheme.colorScheme.error)
    if (picker) {
        val st = rememberTimePickerState(h, m, true)
        Dialog({ picker = false }) {
            Surface(shape = MaterialTheme.shapes.extraLarge, tonalElevation = 6.dp) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    TimePicker(st)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton({ picker = false }) { Text("Cancel") }
                        TextButton({ h = st.hour; m = st.minute; Reminder.save(ctx, true, h, m); picker = false }) { Text("OK") }
                    }
                }
            }
        }
    }
}
