package com.nihongoforge.app

import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// ---------- spaced repetition (Leitner boxes) ----------
val srsIntervals = listOf(0, 1, 2, 4, 8, 16, 32)
fun nextBox(box: Int, grade: Int): Int = when (grade) { 0 -> 0; 1 -> minOf(box + 1, 6); else -> minOf(box + 2, 6) }
fun dueDay(today: Long, box: Int): Long = today + srsIntervals[box]
const val NEW_PER_DAY = 8
const val MAX_SESSION = 20

data class SrsCard(val id: String, val kind: String, val front: String, val reading: String, val en: String, val si: String)

fun allCards(): List<SrsCard> {
    val seen = HashSet<String>(); val out = mutableListOf<SrsCard>()
    fun add(c: SrsCard) { if (seen.add(c.front)) out.add(c) }
    Content.words.forEach { add(SrsCard("w:${it.jp}", "Words", it.jp, it.kana, it.en, it.si)) }
    Content.verbs.forEach { add(SrsCard("v:${it.jp}", "Verbs", it.jp, it.kana, it.en, it.si)) }
    Content.adjectives.forEach { add(SrsCard("a:${it.jp}", "Adjectives", it.jp, it.kana, it.en, it.si)) }
    Content.kanji.forEach { add(SrsCard("k:${it.ch}", "Kanji", it.ch, it.kana, it.en, it.si)) }
    Content.course.flatMap { it.vocab }.forEach { add(SrsCard("c:${it.jp}", "Words", it.jp, it.kana, it.en, it.si)) }
    return out
}

object Srs {
    private fun sp(c: Context) = c.getSharedPreferences("srs", Context.MODE_PRIVATE)
    fun box(c: Context, id: String): Int? = sp(c).let { if (it.contains("b:$id")) it.getInt("b:$id", 0) else null }
    fun due(c: Context, id: String): Long = sp(c).getLong("d:$id", 0)
    fun newToday(c: Context): Int { val s = sp(c); return if (s.getLong("newDay", -1) == today()) s.getInt("newCount", 0) else 0 }

    fun grade(c: Context, id: String, g: Int) {
        val s = sp(c); val b0 = box(c, id)
        val ed = s.edit()
        if (b0 == null) ed.putLong("newDay", today()).putInt("newCount", newToday(c) + 1)
        val b = nextBox(b0 ?: 0, g)
        ed.putInt("b:$id", b).putLong("d:$id", dueDay(today(), b)).apply()
    }

    fun session(c: Context, pool: List<SrsCard>): List<SrsCard> {
        val d = today()
        val due = pool.filter { val b = box(c, it.id); b != null && due(c, it.id) <= d }.sortedBy { due(c, it.id) }
        val fresh = pool.filter { box(c, it.id) == null }.take(maxOf(NEW_PER_DAY - newToday(c), 0))
        return (due + fresh).take(MAX_SESSION)
    }
}

val reviewModes = listOf("Japanese → meaning", "Meaning → Japanese", "Listening")

@Composable
fun ReviewScreen(vm: AppViewModel, p: Profile) {
    val ctx = LocalContext.current
    val si = p.nativeLang == "Sinhala"
    val cards = remember { allCards() }
    var kind by remember { mutableStateOf<String?>(null) }
    var mode by remember { mutableIntStateOf(0) }
    var version by remember { mutableIntStateOf(0) }
    var session by remember { mutableStateOf<List<SrsCard>?>(null) }
    val s = session
    if (s != null) { ReviewSession(vm, s, si, mode) { session = null; version++ }; return }
    val pool = remember(kind, version) { if (kind == null) cards else cards.filter { it.kind == kind } }
    val d = today()
    val dueN = remember(kind, version) { pool.count { val b = Srs.box(ctx, it.id); b != null && Srs.due(ctx, it.id) <= d } }
    val freshN = remember(kind, version) { minOf(pool.count { Srs.box(ctx, it.id) == null }, maxOf(NEW_PER_DAY - Srs.newToday(ctx), 0)) }
    val known = remember(kind, version) { pool.count { (Srs.box(ctx, it.id) ?: 0) >= 4 } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Daily review", style = MaterialTheme.typography.headlineSmall)
        Text("Cards you get right come back after longer and longer gaps (1, 2, 4, 8, 16, 32 days). Cards you miss come back sooner. A few minutes every day works best.")
        Text("What to review", style = MaterialTheme.typography.titleSmall)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf<String?>(null, "Words", "Verbs", "Adjectives", "Kanji").forEach { k -> FilterChip(kind == k, { kind = k }, { Text(k ?: "All") }) }
        }
        Text("How to review", style = MaterialTheme.typography.titleSmall)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            reviewModes.forEachIndexed { i, m -> FilterChip(mode == i, { mode = i }, { Text(m) }) }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Due now: $dueN", style = MaterialTheme.typography.titleMedium)
                Text("New cards available today: $freshN")
                Text("Well remembered (box 4+): $known of ${pool.size}")
            }
        }
        Button({ session = Srs.session(ctx, pool) }, enabled = dueN + freshN > 0, modifier = Modifier.fillMaxWidth()) {
            Text(if (dueN + freshN > 0) "Start review (${minOf(dueN + freshN, MAX_SESSION)} cards)" else "All done for today 🎉")
        }
    }
}

@Composable
fun ReviewSession(vm: AppViewModel, cards: List<SrsCard>, si: Boolean, mode: Int, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val tts = rememberTts()
    val queue = remember { mutableStateListOf<SrsCard>().apply { addAll(cards) } }
    val requeued = remember { mutableSetOf<String>() }
    var shown by remember { mutableStateOf(false) }
    var done by remember { mutableIntStateOf(0) }
    if (queue.isEmpty()) {
        val xp = minOf(done, 20)
        LaunchedEffect(Unit) { if (xp > 0) vm.addXp(xp) }
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("Session complete", fontSize = 26.sp)
            Text("Reviewed $done cards · +$xp XP", modifier = Modifier.padding(top = 8.dp))
            Button(onDone, Modifier.padding(top = 16.dp)) { Text("Back") }
        }
        return
    }
    val c = queue[0]
    LaunchedEffect(c.id, mode) { if (mode == 2) { delay(500); tts.say(c.reading) } }
    fun grade(g: Int) {
        Srs.grade(ctx, c.id, g)
        queue.removeAt(0)
        if (g == 0 && requeued.add(c.id)) queue.add(c) else done++
        shown = false
    }
    val meaning = if (si) c.si else c.en
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("${queue.size} left · ${c.kind} · ${reviewModes[mode]}", fontSize = 13.sp)
        Card(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
            Column(Modifier.padding(24.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                when (mode) {
                    0 -> Text(c.front, fontSize = 44.sp, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
                    1 -> { Text(meaning, fontSize = 28.sp, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center); if (si) Text(c.en, fontSize = 14.sp) }
                    else -> { Text("🔊", fontSize = 44.sp); OutlinedButton({ tts.say(c.reading) }) { Text("Play again") } }
                }
                if (shown) {
                    if (mode != 0) Text(c.front, fontSize = 40.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 12.dp))
                    Text(c.reading, fontSize = 22.sp, modifier = Modifier.padding(top = 8.dp))
                    if (mode != 1) { Text(meaning, fontSize = 18.sp); if (si) Text(c.en, fontSize = 13.sp) }
                    OutlinedButton({ tts.say(c.reading) }, Modifier.padding(top = 8.dp)) { Text("Listen") }
                }
            }
        }
        if (!shown) Button({ shown = true; if (mode != 2) tts.say(c.reading) }, Modifier.fillMaxWidth()) { Text("Show answer") }
        else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton({ grade(0) }, Modifier.weight(1f)) { Text("Again") }
            Button({ grade(1) }, Modifier.weight(1f)) { Text("Good") }
            OutlinedButton({ grade(2) }, Modifier.weight(1f)) { Text("Easy") }
        }
    }
}

// ---------- kanji reading quiz (from example words) ----------
private val exRe = Regex("^(.+?) \\((.+?)\\) (.+)$")

fun kanjiReadingQuestions(): List<Q> {
    val items = Content.kanji.mapNotNull { k -> exRe.find(k.ex)?.let { m -> m.groupValues[1] to m.groupValues[2] } }.distinct()
    return items.shuffled().take(10).map { (w, r) ->
        val wrong = items.map { it.second }.filter { it != r }.distinct().shuffled().take(3)
        Q("$w\n→ reading?", r, (wrong + r).shuffled())
    }
}
