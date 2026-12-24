package com.nihongoforge.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// ---------------- Words ----------------
@Composable
fun WordsScreen(vm: AppViewModel, p: Profile) {
    val tts = rememberTts()
    val learned by vm.learned.collectAsState(initial = emptyList())
    val si = p.nativeLang == "Sinhala"
    var unit by remember { mutableStateOf(Content.units.firstOrNull() ?: "") }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Content.units.forEach { u -> FilterChip(u == unit, { unit = u }, { Text(u) }) }
        }
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Content.words.filter { it.unit == unit }) { w ->
                val key = "w:${w.jp}"
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(w.jp, fontSize = 22.sp)
                            Text("${w.kana} · ${w.romaji}", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                            Text(if (si) w.si else w.en)
                            if (si) Text(w.en, fontSize = 12.sp)
                        }
                        TextButton({ tts.say(w.kana) }) { Text("Listen") }
                        TextButton({ vm.complete(key, 5) }, enabled = key !in learned) { Text(if (key in learned) "✓" else "+5 XP") }
                    }
                }
            }
        }
    }
}

// ---------------- Verbs ----------------
@Composable
fun VerbsScreen(vm: AppViewModel, p: Profile) {
    if (Content.verbs.isEmpty()) { Text("No verb data found.", Modifier.padding(16.dp)); return }
    val tts = rememberTts()
    val learned by vm.learned.collectAsState(initial = emptyList())
    val si = p.nativeLang == "Sinhala"
    var sel by remember { mutableStateOf(Content.verbs[0]) }
    var grp by remember { mutableIntStateOf(0) }
    val key = "v:${sel.jp}"
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(sel.jp, fontSize = 32.sp, color = MaterialTheme.colorScheme.primary)
                        if (sel.kana != sel.jp) Text(sel.kana, fontSize = 16.sp)
                        Text(if (si) sel.si else sel.en)
                        Text(groupName(sel.group), fontSize = 12.sp)
                    }
                    TextButton({ tts.say(sel.kana) }) { Text("Listen") }
                }
                formNames.forEachIndexed { k, name ->
                    val w = conj(sel.jp, sel.group, k); val r = conj(sel.kana, sel.group, k)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(name, Modifier.width(90.dp), fontSize = 12.sp)
                        Text(if (w == r) w else "$w ($r)", Modifier.weight(1f))
                        TextButton({ tts.say(r) }) { Text("▶") }
                    }
                }
                Button({ vm.complete(key, 5) }, enabled = key !in learned) { Text(if (key in learned) "Learned ✓" else "Mark learned +5 XP") }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("All" to 0, "Group 1" to 1, "Group 2" to 2, "Group 3" to 3).forEach { (n, g) -> FilterChip(grp == g, { grp = g }, { Text(n) }) }
        }
        Spacer(Modifier.height(8.dp))
        val shownVerbs = Content.verbs.filter { grp == 0 || it.group == grp }
        LazyVerticalGrid(GridCells.Adaptive(96.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(shownVerbs.size) { i ->
                val v = shownVerbs[i]; val done = "v:${v.jp}" in learned
                Box(Modifier.clip(RoundedCornerShape(12.dp))
                    .background(if (done) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { sel = v; tts.say(v.kana) }.padding(10.dp), contentAlignment = Alignment.Center) {
                    Text(v.jp, fontSize = 17.sp, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

// ---------------- Manners ----------------
@Composable
fun MannersScreen(vm: AppViewModel, p: Profile) {
    val learned by vm.learned.collectAsState(initial = emptyList())
    val si = p.nativeLang == "Sinhala"
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Life in Japan: manners and rules", style = MaterialTheme.typography.titleLarge) }
        items(Content.manners) { m ->
            val key = "m:${m.title}"
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(m.title, style = MaterialTheme.typography.titleMedium)
                    Text(if (si) m.si else m.en, modifier = Modifier.padding(top = 4.dp))
                    if (si) Text(m.en, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                    TextButton({ vm.complete(key, 5) }, enabled = key !in learned) { Text(if (key in learned) "Read ✓" else "Got it +5 XP") }
                }
            }
        }
    }
}

// ---------------- Quiz generators ----------------
fun wordQuestions(si: Boolean): List<Q> {
    val ws = Content.words
    fun m(w: Word) = if (si) w.si else w.en
    val meaning = ws.shuffled().take(6).map { w ->
        val wrong = ws.map { m(it) }.filter { it != m(w) }.distinct().shuffled().take(3)
        Q(w.jp, m(w), (wrong + m(w)).shuffled())
    }
    val reading = ws.filter { it.jp != it.kana }.shuffled().take(6).map { w ->
        val wrong = ws.map { it.kana }.filter { it != w.kana }.distinct().shuffled().take(3)
        Q(w.jp, w.kana, (wrong + w.kana).shuffled())
    }
    return (meaning + reading).shuffled()
}

fun verbQuestions(): List<Q> = Content.verbs.shuffled().take(10).map { v ->
    val k = (0..3).random()
    val forms = (0..3).map { conj(v.jp, v.group, it) }
    Q("${v.jp}\n→ ${formNames[k]}?", forms[k], forms.shuffled())
}

// ---------------- JFT-Basic style mock test ----------------
const val MOCK_MINUTES = 60
val sectionNames = mapOf("vocab" to "Script and Vocabulary", "conv" to "Conversation and Expression", "listen" to "Listening Comprehension", "read" to "Reading Comprehension")

data class JQ(val section: String, val prompt: String, val options: List<String>, val answer: Int, val why: String, val speak: String?)

private fun JftRaw.toJQ(): JQ { val o = (wrong + correct).shuffled(); return JQ(section, prompt, o, o.indexOf(correct), why, speak) }

fun jftQuestions(si: Boolean): List<JQ> {
    val gen = wordQuestions(si).take(3).map { q -> JQ("vocab", q.prompt, q.options, q.options.indexOf(q.answer), "Answer: ${q.answer}", null) }
    fun pick(s: String, n: Int) = Content.jft.filter { it.section == s }.shuffled().take(n).map { it.toJQ() }
    val particles = Content.particles.flatMap { it.drills }.shuffled().take(5).map { d ->
        val o = (d.wrong + d.correct).shuffled(); JQ("conv", d.prompt, o, o.indexOf(d.correct), d.why, null)
    }
    val verbForms = pick("vform", 5).map { it.copy(section = "conv") }
    // 10 vocabulary + 16 conversation/expression (6 situations, 5 particles, 5 verb forms) + 14 listening + 10 reading = 50
    return gen + pick("vocab", 7) + pick("conv", 6) + particles + verbForms + pick("listen", 14) + pick("read", 10)
}

@Composable
fun JftMock(vm: AppViewModel, p: Profile, onExit: () -> Unit) {
    val tts = rememberTts()
    val qs = remember { jftQuestions(p.nativeLang == "Sinhala") }
    var started by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    var i by remember { mutableIntStateOf(0) }
    var left by remember { mutableIntStateOf(MOCK_MINUTES * 60) }
    val picks = remember { mutableStateListOf<Int>().apply { repeat(qs.size) { add(-1) } } }
    val plays = remember { mutableStateListOf<Int>().apply { repeat(qs.size) { add(0) } } }
    LaunchedEffect(started) { if (started) { while (left > 0 && !done) { delay(1000); left-- }; done = true } }

    if (!started) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("JFT-Basic mock test", style = MaterialTheme.typography.headlineSmall)
            Text("${qs.size} questions · $MOCK_MINUTES minutes. The real test has about 50 questions in 60 minutes.")
            Text("Four sections: Script and Vocabulary, Conversation and Expression, Listening, Reading. Audio can be played twice, like the real test. There is no speaking or writing part.")
            Text("This is practice material written for this app, not official questions. Official scores are scaled, so treat your percentage as a rough guide. Try the official sample questions on the Japan Foundation JFT-Basic website too.")
            Button({ started = true }, Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Start") }
            OutlinedButton(onExit, Modifier.fillMaxWidth()) { Text("Back") }
        }
        return
    }
    if (done) {
        val correct = qs.indices.count { picks[it] == qs[it].answer }
        val pct = 100 * correct / qs.size
        LaunchedEffect(Unit) { vm.saveResult("JFT mock", correct, qs.size); if (correct > 0) vm.addXp(correct * 2) }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Result: $correct / ${qs.size} ($pct%)", fontSize = 26.sp)
            Text(if (pct >= 80) "Strong. Keep this level and you are on track." else "Keep practising. Review the mistakes below, then try again.")
            Text("By section", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            qs.indices.groupBy { qs[it].section }.forEach { (sec, idx) ->
                Text("${sectionNames[sec] ?: sec}: ${idx.count { picks[it] == qs[it].answer }} / ${idx.size}")
            }
            Text("Review", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            qs.indices.filter { picks[it] != qs[it].answer }.forEach { n ->
                val q = qs[n]
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(q.prompt)
                        Text("Your answer: " + (q.options.getOrNull(picks[n]) ?: "(none)"))
                        Text("Correct: ${q.options[q.answer]}", color = MaterialTheme.colorScheme.primary)
                        Text(q.why, fontSize = 12.sp)
                    }
                }
            }
            Button(onExit, Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Back to menu") }
        }
        return
    }
    val q = qs[i]
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text("${i + 1} / ${qs.size} · ${sectionNames[q.section]}", Modifier.weight(1f), fontSize = 13.sp)
            Text("⏱ %02d:%02d".format(left / 60, left % 60))
        }
        LinearProgressIndicator(progress = { (i + 1) / qs.size.toFloat() }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
        Text(q.prompt, fontSize = 20.sp, modifier = Modifier.padding(vertical = 8.dp))
        val sp = q.speak
        if (sp != null) OutlinedButton({ plays[i] = plays[i] + 1; tts.say(sp) }, enabled = plays[i] < 2, modifier = Modifier.fillMaxWidth()) {
            Text("🔊 Play audio (${2 - plays[i]} left)")
        }
        q.options.forEachIndexed { idx, o ->
            if (picks[i] == idx) Button({ picks[i] = idx }, Modifier.fillMaxWidth().padding(vertical = 4.dp)) { Text(o) }
            else OutlinedButton({ picks[i] = idx }, Modifier.fillMaxWidth().padding(vertical = 4.dp)) { Text(o) }
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton({ i-- }, enabled = i > 0, modifier = Modifier.weight(1f)) { Text("Previous") }
            Button({ if (i == qs.size - 1) done = true else i++ }, Modifier.weight(1f)) { Text(if (i == qs.size - 1) "Finish" else "Next") }
        }
    }
}

// ---------------- Word match game ----------------
@Composable
fun WordMatchGame(vm: AppViewModel, p: Profile, onExit: () -> Unit) {
    val si = p.nativeLang == "Sinhala"
    val rounds = remember {
        (0 until 5).map {
            val ws = Content.words.shuffled().distinctBy { w -> if (si) w.si else w.en }.take(5)
            Act.Match(ws.map { w -> w.jp to (if (si) w.si else w.en) }, "")
        }
    }
    var i by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var answered by remember(i) { mutableStateOf(false) }
    if (i >= rounds.size) {
        LaunchedEffect(Unit) { vm.saveResult("Word match", score, rounds.size); if (score > 0) vm.addXp(score * 3) }
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("Perfect rounds: $score / ${rounds.size}", fontSize = 26.sp); Text("+${score * 3} XP")
            Button(onExit, Modifier.padding(top = 16.dp)) { Text("Back to menu") }
        }
        return
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        Text("Word match · round ${i + 1} / ${rounds.size}")
        key(i) { MatchAct(rounds[i]) { ok -> if (!answered) { answered = true; if (ok) score++ } } }
        if (answered) Button({ i++ }, Modifier.fillMaxWidth().padding(top = 12.dp)) { Text(if (i == rounds.size - 1) "Finish" else "Next") }
    }
}
