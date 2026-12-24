package com.nihongoforge.app

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun levelOf(xp: Int) = xp / 100 + 1
private val levelNames = listOf("Beginner", "Novice", "Student", "Explorer", "Adept", "Expert", "Master", "Sensei")
fun levelName(level: Int) = levelNames[(level - 1).coerceIn(0, levelNames.size - 1)]

data class Daily(val day: Long, val items: Int = 0, val lessons: Int = 0, val quizzes: Int = 0, val correct: Int = 0)
data class Snapshot(val daily: Daily, val hist: Map<Long, Int>, val claimed: Set<String>)

data class Challenge(val id: String, val title: String, val target: Int, val xp: Int, val progress: (Daily) -> Int)
val challengePool = listOf(
    Challenge("items3", "Learn 3 new characters, kanji or numbers", 3, 15) { it.items },
    Challenge("items5", "Learn 5 new items", 5, 25) { it.items },
    Challenge("lesson1", "Complete a Survival lesson", 1, 20) { it.lessons },
    Challenge("quiz1", "Finish a quiz", 1, 15) { it.quizzes },
    Challenge("quiz2", "Finish 2 quizzes", 2, 25) { it.quizzes },
    Challenge("correct8", "Answer 8 quiz questions correctly", 8, 20) { it.correct }
)
fun challengesFor(day: Long): List<Challenge> = challengePool.shuffled(kotlin.random.Random(day)).take(3)
const val WEEKLY_TARGET = 150
const val WEEKLY_REWARD = 50

/** Daily counters, 14-day XP history and claimed rewards, kept on the device. */
object Stats {
    private fun sp(c: Context) = c.getSharedPreferences("stats", Context.MODE_PRIVATE)

    fun load(c: Context): Snapshot {
        val s = sp(c); val d = today()
        val daily = if (s.getLong("day", -1) == d)
            Daily(d, s.getInt("items", 0), s.getInt("lessons", 0), s.getInt("quizzes", 0), s.getInt("correct", 0)) else Daily(d)
        val hist = (s.getString("hist", "") ?: "").split(",").filter { it.contains(":") }
            .associate { val (a, b) = it.split(":"); a.toLong() to b.toInt() }
        val claimed = (s.getString("claimed", "") ?: "").split(",").filter { it.isNotBlank() }.toSet()
        return Snapshot(daily, hist, claimed)
    }

    fun record(c: Context, items: Int = 0, lessons: Int = 0, quizzes: Int = 0, correct: Int = 0, xp: Int = 0) {
        val snap = load(c); val d = snap.daily
        val hist = snap.hist.toMutableMap()
        if (xp > 0) hist[d.day] = (hist[d.day] ?: 0) + xp
        val keep = hist.filterKeys { it >= d.day - 14 }
        sp(c).edit().putLong("day", d.day).putInt("items", d.items + items).putInt("lessons", d.lessons + lessons)
            .putInt("quizzes", d.quizzes + quizzes).putInt("correct", d.correct + correct)
            .putString("hist", keep.entries.joinToString(",") { "${it.key}:${it.value}" }).apply()
    }

    fun claim(c: Context, key: String) {
        val all = (load(c).claimed + key).toList().takeLast(60)
        sp(c).edit().putString("claimed", all.joinToString(",")).apply()
    }
}

data class AchCtx(val xp: Int, val streak: Int, val hira: Int, val kata: Int, val kanji: Int, val nums: Int, val lessons: Int, val quizzes: Int, val perfect: Int)
data class Ach(val emoji: String, val title: String, val desc: String, val target: Int, val value: (AchCtx) -> Int)
val achievements = listOf(
    Ach("🌱", "First Step", "Learn your first item", 1) { it.hira + it.kata + it.kanji + it.nums + it.lessons },
    Ach("あ", "Hiragana Master", "Learn all 46 hiragana", 46) { it.hira },
    Ach("ア", "Katakana Master", "Learn all 46 katakana", 46) { it.kata },
    Ach("📖", "Kanji Explorer", "Learn 10 kanji", 10) { it.kanji },
    Ach("🔢", "Number Ninja", "Learn all numbers, prices and times", numTotal) { it.nums },
    Ach("🎒", "Survivor", "Complete 5 Survival lessons", 5) { it.lessons },
    Ach("🏅", "Survival Expert", "Complete every Survival lesson", lessons.size) { it.lessons },
    Ach("🔥", "3-Day Streak", "Study 3 days in a row", 3) { it.streak },
    Ach("🔥", "7-Day Streak", "Study 7 days in a row", 7) { it.streak },
    Ach("🔥", "30-Day Streak", "Study 30 days in a row", 30) { it.streak },
    Ach("⭐", "500 XP", "Earn 500 XP", 500) { it.xp },
    Ach("🌟", "1000 XP", "Earn 1000 XP", 1000) { it.xp },
    Ach("📝", "Quiz Taker", "Finish a quiz", 1) { it.quizzes },
    Ach("💯", "Perfectionist", "Get a perfect quiz score", 1) { it.perfect }
)

@Composable
fun Gamification(vm: AppViewModel, p: Profile) {
    val st by vm.stats.collectAsState()
    val learned by vm.learned.collectAsState(initial = emptyList())
    val quizCount by vm.quizCount.collectAsState(initial = 0)
    val perfect by vm.perfectCount.collectAsState(initial = 0)
    val user by vm.user.collectAsState()
    val board by vm.board.collectAsState()
    val boardMsg by vm.boardMsg.collectAsState()
    val d = today()
    val level = levelOf(p.xp)
    val hiraSet = remember { hiragana.map { it.ch }.toSet() }
    val kataSet = remember { katakana.map { it.ch }.toSet() }
    val ctx = AchCtx(p.xp, if (p.lastDay >= d - 1) p.streak else 0, learned.count { it in hiraSet }, learned.count { it in kataSet },
        learned.count { it.startsWith("k:") }, learned.count { it.startsWith("n:") }, learned.count { it.startsWith("lesson:") }, quizCount, perfect)

    Spacer(Modifier.height(16.dp))
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Level $level · ${levelName(level)}", style = MaterialTheme.typography.titleMedium)
            LinearProgressIndicator(progress = { (p.xp % 100) / 100f }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
            Text("${p.xp % 100} / 100 XP to level ${level + 1}", fontSize = 12.sp)
        }
    }

    Spacer(Modifier.height(12.dp))
    val days = (d - 6..d).toList()
    val vals = days.map { st.hist[it] ?: 0 }
    val mx = maxOf(vals.max(), 1)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Weekly activity · ${vals.sum()} XP", style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
                days.forEachIndexed { i, day ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${vals[i]}", fontSize = 10.sp)
                        Box(Modifier.width(24.dp).height((60f * vals[i] / mx).dp.coerceAtLeast(2.dp)).background(MaterialTheme.colorScheme.primary))
                        Text(listOf("M", "T", "W", "T", "F", "S", "S")[((day + 3) % 7).toInt()], fontSize = 12.sp)
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Daily challenges", style = MaterialTheme.typography.titleMedium)
            challengesFor(d).forEach { c ->
                val prog = c.progress(st.daily); val key = "$d:${c.id}"
                ChallengeRow(c.title, prog, c.target, c.xp, key in st.claimed) { vm.claim(key, c.xp) }
            }
            val bucket = d / 7
            val weekXp = st.hist.filterKeys { it / 7 == bucket }.values.sum()
            val wkey = "w:$bucket"
            Text("Weekly challenge", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            ChallengeRow("Earn $WEEKLY_TARGET XP this week", weekXp, WEEKLY_TARGET, WEEKLY_REWARD, wkey in st.claimed) { vm.claim(wkey, WEEKLY_REWARD) }
        }
    }

    Spacer(Modifier.height(12.dp))
    val unlocked = achievements.count { it.value(ctx) >= it.target }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Achievements · $unlocked / ${achievements.size}", style = MaterialTheme.typography.titleMedium)
            achievements.forEach { a ->
                val v = a.value(ctx).coerceAtMost(a.target); val done = v >= a.target
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (done) a.emoji else "🔒", fontSize = 26.sp, modifier = Modifier.width(44.dp))
                    Column(Modifier.weight(1f)) {
                        Text(a.title, style = MaterialTheme.typography.titleSmall); Text(a.desc, fontSize = 12.sp)
                        if (!done) LinearProgressIndicator(progress = { v / a.target.toFloat() }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                    }
                    Text(if (done) "✓" else "$v/${a.target}", fontSize = 12.sp)
                }
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Leaderboard", style = MaterialTheme.typography.titleMedium)
            if (user == null) Text("Sign in (Settings) to join the leaderboard.", modifier = Modifier.padding(top = 8.dp))
            else {
                OutlinedButton({ vm.refreshBoard() }, Modifier.padding(vertical = 8.dp)) { Text("Refresh leaderboard") }
                if (boardMsg.isNotEmpty()) Text(boardMsg)
                board.forEachIndexed { i, (name, xp) -> Text("${i + 1}. $name — $xp XP") }
            }
        }
    }
    Spacer(Modifier.height(24.dp))
}

@Composable
private fun ChallengeRow(title: String, prog: Int, target: Int, xp: Int, claimed: Boolean, onClaim: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title)
            LinearProgressIndicator(progress = { prog.coerceAtMost(target) / target.toFloat() }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
            Text("${prog.coerceAtMost(target)} / $target · +$xp XP", fontSize = 12.sp)
        }
        Spacer(Modifier.width(8.dp))
        Button(onClaim, enabled = prog >= target && !claimed) { Text(if (claimed) "Claimed" else "Claim") }
    }
}
