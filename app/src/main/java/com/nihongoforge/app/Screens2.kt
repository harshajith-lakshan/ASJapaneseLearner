package com.nihongoforge.app

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

@Composable
fun rememberTts(): TextToSpeech {
    val ctx = LocalContext.current
    val tts = remember {
        var t: TextToSpeech? = null
        t = TextToSpeech(ctx) { s -> if (s == TextToSpeech.SUCCESS) t?.language = Locale.JAPANESE }
        t!!
    }
    DisposableEffect(Unit) { onDispose { tts.shutdown() } }
    return tts
}
fun TextToSpeech.say(t: String) { speak(t, TextToSpeech.QUEUE_FLUSH, null, "u") }

@Composable
fun KanaScreen(vm: AppViewModel) {
    val tts = rememberTts()
    val learned by vm.learned.collectAsState(initial = emptyList())
    var kat by remember { mutableStateOf(false) }
    val chars = if (kat) katakana else hiragana
    var sel by remember(kat) { mutableStateOf(chars[0]) }
    var trace by remember { mutableStateOf(false) }
    if (trace) TraceDialog(sel.ch) { trace = false }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(!kat, { kat = false }, { Text("ひらがな") })
            FilterChip(kat, { kat = true }, { Text("カタカナ") })
        }
        Spacer(Modifier.height(8.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(sel.ch, fontSize = 72.sp, color = MaterialTheme.colorScheme.primary)
                Text(sel.romaji, fontSize = 20.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { tts.say(sel.ch) }) { Text("Listen") }
                    OutlinedButton(onClick = { trace = true }) { Text("Trace") }
                }
                Button(onClick = { vm.markLearned(sel.ch) }, enabled = sel.ch !in learned) {
                    Text(if (sel.ch in learned) "Learned ✓" else "Mark learned +10 XP")
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(GridCells.Adaptive(64.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(chars.size) { i ->
                val k = chars[i]; val done = k.ch in learned
                Box(Modifier.clip(RoundedCornerShape(12.dp))
                    .background(if (done) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { sel = k; tts.say(k.ch) }.padding(10.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(k.ch, fontSize = 26.sp, textAlign = TextAlign.Center); Text(k.romaji, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun LessonsScreen(vm: AppViewModel, p: Profile) {
    val tts = rememberTts()
    val learned by vm.learned.collectAsState(initial = emptyList())
    var open by remember { mutableStateOf<Lesson?>(null) }
    val si = p.nativeLang == "Sinhala"
    val l = open
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (l == null) {
            item { Text("Survival Path", style = MaterialTheme.typography.headlineSmall) }
            items(lessons) { ls ->
                val done = "lesson:${ls.id}" in learned
                Card(Modifier.fillMaxWidth().clickable { open = ls }) {
                    Column(Modifier.padding(16.dp)) {
                        Text(if (si) ls.titleSi else ls.title, style = MaterialTheme.typography.titleMedium)
                        Text("${ls.phrases.size} phrases" + if (done) " · Completed ✓" else "")
                    }
                }
            }
        } else {
            item {
                TextButton({ open = null }) { Text("← Back") }
                Text(if (si) l.titleSi else l.title, style = MaterialTheme.typography.headlineSmall)
            }
            items(l.phrases) { ph ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(ph.jp, fontSize = 22.sp); Text(ph.romaji, color = MaterialTheme.colorScheme.primary)
                            Text(if (si) ph.si else ph.en); if (si) Text(ph.en, fontSize = 12.sp)
                        }
                        TextButton({ tts.say(ph.jp) }) { Text("Listen") }
                    }
                    SpeakCard(ph.jp, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
                }
            }
            item {
                val done = "lesson:${l.id}" in learned
                Button({ vm.complete("lesson:${l.id}", 20) }, enabled = !done, modifier = Modifier.fillMaxWidth()) {
                    Text(if (done) "Lesson completed ✓" else "Complete lesson +20 XP")
                }
            }
        }
    }
}

data class Q(val prompt: String, val answer: String, val options: List<String>, val speak: String? = null)

fun kanaQuestions(list: List<Kana>): List<Q> = list.shuffled().take(10).map { k ->
    val wrong = list.map { it.romaji }.filter { it != k.romaji }.distinct().shuffled().take(3)
    Q(k.ch, k.romaji, (wrong + k.romaji).shuffled())
}

fun phraseQuestions(si: Boolean): List<Q> {
    val all = lessons.flatMap { it.phrases }
    fun m(p: Phrase) = if (si) p.si else p.en
    return all.shuffled().take(8).map { ph ->
        val wrong = all.map { m(it) }.filter { it != m(ph) }.distinct().shuffled().take(3)
        Q(ph.jp, m(ph), (wrong + m(ph)).shuffled())
    }
}

@Composable
fun QuizScreen(vm: AppViewModel, p: Profile) {
    var run by remember { mutableStateOf<Pair<String, List<Q>>?>(null) }
    var speaking by remember { mutableStateOf(false) }
    var jft by remember { mutableStateOf(false) }
    var wmatch by remember { mutableStateOf(false) }
    val results by vm.results.collectAsState(initial = emptyList())
    val si = p.nativeLang == "Sinhala"
    val r = run
    if (speaking) SpeakingQuiz(vm, p) { speaking = false } else if (jft) JftMock(vm, p) { jft = false } else if (wmatch) WordMatchGame(vm, p) { wmatch = false } else if (r == null) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Quiz", style = MaterialTheme.typography.headlineSmall)
            Text("15 seconds per question. 2 XP for every correct answer.")
            Button({ run = "Hiragana" to kanaQuestions(hiragana) }, Modifier.fillMaxWidth()) { Text("Hiragana quiz") }
            Button({ run = "Katakana" to kanaQuestions(katakana) }, Modifier.fillMaxWidth()) { Text("Katakana quiz") }
            Button({ run = "Survival phrases" to phraseQuestions(si) }, Modifier.fillMaxWidth()) { Text("Survival phrases quiz") }
            Button({ run = "Kanji" to kanjiQuestions(si) }, Modifier.fillMaxWidth()) { Text("Kanji quiz") }
            Button({ run = "Numbers (listening)" to numberQuestions() }, Modifier.fillMaxWidth()) { Text("Numbers listening quiz") }
            Button({ speaking = true }, Modifier.fillMaxWidth()) { Text("Speaking quiz 🎤") }
            Button({ run = "Vocabulary" to wordQuestions(si) }, Modifier.fillMaxWidth()) { Text("Vocabulary quiz") }
            Button({ wmatch = true }, Modifier.fillMaxWidth()) { Text("Word match game") }
            Button({ run = "Verb forms" to verbQuestions() }, Modifier.fillMaxWidth()) { Text("Verb forms quiz") }
            Button({ run = "Grammar" to grammarQuestions() }, Modifier.fillMaxWidth()) { Text("Grammar quiz") }
            Button({ run = "Particles" to particleQuestions() }, Modifier.fillMaxWidth()) { Text("Particles quiz (は が を に で...)") }
            Button({ run = "Kanji readings" to kanjiReadingQuestions() }, Modifier.fillMaxWidth()) { Text("Kanji readings quiz") }
            Button({ run = "Adjective forms" to adjectiveQuestions() }, Modifier.fillMaxWidth()) { Text("Adjective forms quiz") }
            Button({ jft = true }, Modifier.fillMaxWidth()) { Text("JFT-Basic mock test") }
            if (results.isNotEmpty()) {
                Text("Recent results", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
                results.forEach { Text("${it.quiz}: ${it.score} / ${it.total}") }
            }
        }
    } else QuizRun(vm, r.first, r.second) { run = null }
}

@Composable
fun QuizRun(vm: AppViewModel, name: String, qs: List<Q>, onExit: () -> Unit) {
    val tts = rememberTts()
    var i by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var picked by remember { mutableStateOf<String?>(null) }
    var left by remember(i) { mutableIntStateOf(15) }
    if (i >= qs.size) {
        LaunchedEffect(Unit) { vm.saveResult(name, score, qs.size); if (score > 0) vm.addXp(score * 2) }
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("Score: $score / ${qs.size}", fontSize = 28.sp); Text("+${score * 2} XP")
            Button(onExit, Modifier.padding(top = 16.dp)) { Text("Back to menu") }
        }
        return
    }
    val q = qs[i]
    LaunchedEffect(i) { val t = q.speak; if (t != null) { delay(700); tts.say(t) } }
    LaunchedEffect(i, picked) {
        if (picked == null) { while (left > 0) { delay(1000); left-- }; if (picked == null) picked = "" }
    }
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Row(Modifier.fillMaxWidth()) { Text("Question ${i + 1} / ${qs.size}", Modifier.weight(1f)); Text("⏱ ${left}s") }
        LinearProgressIndicator(progress = { i / qs.size.toFloat() }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
        Text(q.prompt, fontSize = if (q.prompt.length > 3) 26.sp else 56.sp, modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp), textAlign = TextAlign.Center)
        val sp = q.speak
        if (sp != null) OutlinedButton({ tts.say(sp) }, Modifier.fillMaxWidth()) { Text("Listen again") }
        if (picked == "") Text("Time's up!", color = Color(0xFFC62828), modifier = Modifier.padding(vertical = 4.dp))
        q.options.forEach { o ->
            val c = when { picked == null -> MaterialTheme.colorScheme.primary; o == q.answer -> Color(0xFF2E7D32); o == picked -> Color(0xFFC62828); else -> Color.Gray }
            Button({ if (picked == null) { picked = o; if (o == q.answer) score++ } },
                Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = ButtonDefaults.buttonColors(containerColor = c)) { Text(o) }
        }
        if (picked != null) Button({ i++; picked = null }, Modifier.fillMaxWidth().padding(top = 12.dp)) { Text(if (i == qs.size - 1) "Finish" else "Next") }
    }
}
