package com.nihongoforge.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class Dlg(val who: String, val jp: String, val romaji: String, val en: String, val si: String)

sealed class Act {
    data class Choice(val kind: String, val prompt: String, val correct: String, val wrong: List<String>, val why: String, val speak: String? = null) : Act()
    data class Order(val hint: String, val tokens: List<String>, val why: String) : Act()
    data class Match(val pairs: List<Pair<String, String>>, val why: String) : Act()
    data class Speak(val target: String) : Act()
}

data class CourseLesson(
    val id: String, val title: String, val titleSi: String, val cando: String, val candoSi: String,
    val vocab: List<Word>, val dialogue: List<Dlg>, val noteEn: String, val noteSi: String, val acts: List<Act>
)

fun parseCourse(t: String): List<CourseLesson> {
    class B(val id: String, val title: String, val si: String, val c: String, val cs: String) {
        val v = mutableListOf<Word>(); val d = mutableListOf<Dlg>(); var ne = ""; var ns = ""; val a = mutableListOf<Act>()
        fun build() = CourseLesson(id, title, si, c, cs, v, d, ne, ns, a)
    }
    val out = mutableListOf<CourseLesson>()
    var cur: B? = null
    t.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.forEach { line ->
        val f = line.split("|")
        if (f[0] == "L" && f.size >= 6) { cur?.let { out.add(it.build()) }; cur = B(f[1], f[2], f[3], f[4], f[5]); return@forEach }
        val b = cur ?: return@forEach
        when (f[0]) {
            "V" -> if (f.size >= 6) b.v.add(Word(b.id, f[1], f[2], f[3], f[4], f[5]))
            "D" -> if (f.size >= 6) b.d.add(Dlg(f[1], f[2], f[3], f[4], f[5]))
            "N" -> if (f.size >= 3) { b.ne = f[1]; b.ns = f[2] }
            "A" -> when (f.getOrNull(1)) {
                "mcq", "fill" -> if (f.size >= 8) b.a.add(Act.Choice(f[1], f[2], f[3], listOf(f[4], f[5], f[6]), f[7]))
                "listen" -> if (f.size >= 9) b.a.add(Act.Choice("listen", f[3], f[4], listOf(f[5], f[6], f[7]), f[8], f[2]))
                "order" -> if (f.size >= 5) b.a.add(Act.Order(f[2], f[3].split("/"), f[4]))
                "match" -> if (f.size >= 4) b.a.add(Act.Match(f[2].split(";").map { val (x, y) = it.split("="); x to y }, f[3]))
                "speak" -> if (f.size >= 3) b.a.add(Act.Speak(f[2]))
            }
        }
    }
    cur?.let { out.add(it.build()) }
    return out
}

@Composable
fun CourseScreen(vm: AppViewModel, p: Profile) {
    val tts = rememberTts()
    val learned by vm.learned.collectAsState(initial = emptyList())
    val si = p.nativeLang == "Sinhala"
    var open by remember { mutableStateOf<CourseLesson?>(null) }
    var run by remember { mutableStateOf(false) }
    val l = open
    if (l != null && run) { ActivityRunner(vm, l) { run = false }; return }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (l == null) {
            item { Text("Course", style = MaterialTheme.typography.headlineSmall) }
            items(Content.course) { c ->
                Card(Modifier.fillMaxWidth().clickable { open = c }) {
                    Column(Modifier.padding(16.dp)) {
                        Text(if (si) c.titleSi else c.title, style = MaterialTheme.typography.titleMedium)
                        Text(if (si) c.candoSi else c.cando, fontSize = 13.sp)
                        Text(if ("course:${c.id}" in learned) "Completed ✓" else "${c.vocab.size} words · ${c.acts.size} activities", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        } else {
            item {
                TextButton({ open = null }) { Text("← Back") }
                Text(if (si) l.titleSi else l.title, style = MaterialTheme.typography.headlineSmall)
                Text("Goal: " + (if (si) l.candoSi else l.cando), modifier = Modifier.padding(top = 4.dp))
                Text("1. Words", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
            }
            items(l.vocab) { w ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(w.jp, fontSize = 20.sp)
                            Text("${w.kana} · ${w.romaji}", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                            Text(if (si) w.si else w.en); if (si) Text(w.en, fontSize = 12.sp)
                        }
                        TextButton({ tts.say(w.kana) }) { Text("Listen") }
                    }
                }
            }
            item { Text("2. Dialogue", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp)) }
            items(l.dialogue) { d ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(d.who, fontSize = 12.sp)
                            Text(d.jp, fontSize = 18.sp)
                            Text(d.romaji, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                            Text(if (si) d.si else d.en); if (si) Text(d.en, fontSize = 12.sp)
                        }
                        TextButton({ tts.say(d.jp) }) { Text("Listen") }
                    }
                }
            }
            item {
                Text("3. Grammar note", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
                Card(Modifier.fillMaxWidth()) { Text(if (si) l.noteSi else l.noteEn, Modifier.padding(16.dp)) }
                Text("4. Activities", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
                Button({ run = true }, Modifier.fillMaxWidth()) { Text("Start activities (${l.acts.size})") }
            }
        }
    }
}

@Composable
fun ActivityRunner(vm: AppViewModel, l: CourseLesson, onExit: () -> Unit) {
    var i by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var answered by remember(i) { mutableStateOf(false) }
    val n = l.acts.size
    if (i >= n) {
        val pass = score * 10 >= n * 7
        LaunchedEffect(Unit) {
            vm.saveResult("Lesson ${l.id}", score, n)
            if (score > 0) vm.addXp(score * 3)
            if (pass) vm.complete("course:${l.id}", 20)
        }
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("Score: $score / $n", fontSize = 28.sp)
            Text(if (pass) "Lesson completed! +20 XP bonus (first time)" else "Pass mark is 70%. Review the lesson and try again.", modifier = Modifier.padding(top = 8.dp))
            Button(onExit, Modifier.padding(top = 16.dp)) { Text("Back to lesson") }
        }
        return
    }
    val done: (Boolean) -> Unit = { ok -> if (!answered) { answered = true; if (ok) score++ } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        Text("Activity ${i + 1} / $n")
        LinearProgressIndicator(progress = { i / n.toFloat() }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
        key(i) {
            when (val a = l.acts[i]) {
                is Act.Choice -> ChoiceAct(a, done)
                is Act.Order -> OrderAct(a, done)
                is Act.Match -> MatchAct(a, done)
                is Act.Speak -> SpeakAct(a, done)
            }
        }
        if (answered) Button({ i++ }, Modifier.fillMaxWidth().padding(top = 12.dp)) { Text(if (i == n - 1) "Finish" else "Next") }
    }
}

@Composable
fun ChoiceAct(a: Act.Choice, onResult: (Boolean) -> Unit) {
    val tts = rememberTts()
    val options = remember(a) { (a.wrong + a.correct).shuffled() }
    var picked by remember(a) { mutableStateOf<String?>(null) }
    Text(a.prompt, fontSize = 20.sp, modifier = Modifier.padding(vertical = 12.dp))
    a.speak?.let { sp -> OutlinedButton({ tts.say(sp) }, Modifier.fillMaxWidth()) { Text("🔊 Listen") } }
    options.forEach { o ->
        val c = when { picked == null -> MaterialTheme.colorScheme.primary; o == a.correct -> Color(0xFF2E7D32); o == picked -> Color(0xFFC62828); else -> Color.Gray }
        Button({ if (picked == null) { picked = o; onResult(o == a.correct) } }, Modifier.fillMaxWidth().padding(vertical = 4.dp),
            colors = ButtonDefaults.buttonColors(containerColor = c)) { Text(o) }
    }
    if (picked != null) Text(a.why, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
}

@Composable
fun OrderAct(a: Act.Order, onResult: (Boolean) -> Unit) {
    val items = remember(a) { a.tokens.shuffled() }
    val chosen = remember(a) { mutableStateListOf<Int>() }
    var result by remember(a) { mutableStateOf<Boolean?>(null) }
    Text("Put the words in order:", modifier = Modifier.padding(top = 12.dp))
    Text(a.hint, fontSize = 18.sp, modifier = Modifier.padding(vertical = 4.dp))
    Text(chosen.joinToString("") { items[it] }.ifEmpty { "…" }, fontSize = 24.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(vertical = 12.dp))
    items.indices.chunked(3).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { idx -> OutlinedButton({ chosen.add(idx) }, enabled = idx !in chosen && result == null) { Text(items[idx]) } }
        }
    }
    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton({ chosen.removeLastOrNull() }, enabled = chosen.isNotEmpty() && result == null) { Text("Undo") }
        Button({
            val ok = chosen.joinToString("") { items[it] } == a.tokens.joinToString("")
            result = ok; onResult(ok)
        }, enabled = chosen.size == items.size && result == null) { Text("Check") }
    }
    result?.let { ok ->
        Text(if (ok) "Correct!" else "Correct order: ${a.tokens.joinToString("")}", color = if (ok) Color(0xFF2E7D32) else Color(0xFFC62828), modifier = Modifier.padding(top = 8.dp))
        Text(a.why, fontSize = 13.sp)
    }
}

@Composable
fun MatchAct(a: Act.Match, onResult: (Boolean) -> Unit) {
    val left = remember(a) { a.pairs.map { it.first } }
    val right = remember(a) { a.pairs.map { it.second }.shuffled() }
    val matched = remember(a) { mutableStateListOf<String>() }
    var sel by remember(a) { mutableStateOf<String?>(null) }
    var mistakes by remember(a) { mutableIntStateOf(0) }
    Text("Match each word with its meaning:", modifier = Modifier.padding(vertical = 12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            left.forEach { w ->
                if (sel == w) Button({ sel = null }, Modifier.fillMaxWidth()) { Text(w) }
                else OutlinedButton({ sel = w }, Modifier.fillMaxWidth(), enabled = w !in matched) { Text(w) }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            right.forEach { m ->
                val isDone = a.pairs.any { it.second == m && it.first in matched }
                OutlinedButton({
                    val s = sel
                    if (s != null) {
                        if (a.pairs.first { it.first == s }.second == m) {
                            matched.add(s)
                            if (matched.size == a.pairs.size) onResult(mistakes == 0)
                        } else mistakes++
                        sel = null
                    }
                }, Modifier.fillMaxWidth(), enabled = !isDone) { Text(m) }
            }
        }
    }
    Text("Mistakes: $mistakes", fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
    if (matched.size == a.pairs.size) Text(if (mistakes == 0) "Perfect! ${a.why}" else "Done. ${a.why}", modifier = Modifier.padding(top = 4.dp))
}

@Composable
fun SpeakAct(a: Act.Speak, onResult: (Boolean) -> Unit) {
    val tts = rememberTts()
    var best by remember(a) { mutableIntStateOf(-1) }
    var finished by remember(a) { mutableStateOf(false) }
    Text("Say it aloud:", modifier = Modifier.padding(top = 12.dp))
    Text(a.target, fontSize = 24.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(vertical = 8.dp))
    OutlinedButton({ tts.say(a.target) }) { Text("Listen first") }
    SpeakCard(a.target, Modifier.padding(top = 8.dp)) { best = maxOf(best, it) }
    if (!finished) Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button({ finished = true; onResult(best >= 70) }, enabled = best >= 0) { Text("Done (70% to pass)") }
        TextButton({ finished = true; onResult(false) }) { Text("Skip") }
    }
}
