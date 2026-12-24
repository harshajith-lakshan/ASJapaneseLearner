package com.nihongoforge.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val adjFormNames = listOf("Present", "Negative", "Past", "Past negative", "Before a noun")

/** type "i" or "na". kind indexes adjFormNames. */
fun adjForm(a: String, type: String, kind: Int): String =
    if (type == "i") {
        val s = if (a == "いい") "よ" else a.dropLast(1)
        listOf(a + "です", s + "くないです", s + "かったです", s + "くなかったです", a)[kind]
    } else listOf(a + "です", a + "じゃありません", a + "でした", a + "じゃありませんでした", a + "な")[kind]

fun grammarQuestions(): List<Q> =
    Content.grammar.flatMap { it.drills }.shuffled().take(10).map { Q(it.prompt, it.correct, (it.wrong + it.correct).shuffled()) }

fun particleQuestions(): List<Q> =
    Content.particles.flatMap { it.drills }.shuffled().take(10).map { Q(it.prompt, it.correct, (it.wrong + it.correct).shuffled()) }

fun adjectiveQuestions(): List<Q> = Content.adjectives.shuffled().take(10).map { a ->
    val k = (0..3).random()
    val forms = (0..4).map { adjForm(a.jp, a.type, it) }
    val wrong = forms.filterIndexed { i, _ -> i != k }.shuffled().take(3)
    Q("${a.jp}\n→ ${adjFormNames[k]}?", forms[k], (wrong + forms[k]).shuffled())
}

@Composable
fun GrammarScreen(vm: AppViewModel, p: Profile, list: List<Grammar> = Content.grammar, prefix: String = "g", title: String = "Grammar") {
    val tts = rememberTts()
    val learned by vm.learned.collectAsState(initial = emptyList())
    val si = p.nativeLang == "Sinhala"
    var open by remember { mutableStateOf<Grammar?>(null) }
    var practice by remember { mutableStateOf(false) }
    val g = open
    if (g != null && practice) {
        QuizRun(vm, "Grammar ${g.id}", remember(g) { g.drills.map { Q(it.prompt, it.correct, (it.wrong + it.correct).shuffled()) } }) { practice = false }
        return
    }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (g == null) {
            item { Text(title, style = MaterialTheme.typography.headlineSmall) }
            items(list) { x ->
                Card(Modifier.fillMaxWidth().clickable { open = x }) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${x.id}. ${x.title}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        if ("$prefix:${x.id}" in learned) Text("✓")
                    }
                }
            }
        } else {
            val key = "$prefix:${g.id}"
            item {
                TextButton({ open = null }) { Text("← Back") }
                Text(g.title, style = MaterialTheme.typography.headlineSmall)
                Text(if (si) g.si else g.en, modifier = Modifier.padding(top = 8.dp))
                if (si) Text(g.en, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
            }
            items(g.examples) { e ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(e.jp, fontSize = 20.sp); Text(e.romaji, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                            Text(if (si) e.si else e.en); if (si) Text(e.en, fontSize = 12.sp)
                        }
                        TextButton({ tts.say(e.jp) }) { Text("Listen") }
                    }
                }
            }
            item {
                Button({ practice = true }, Modifier.fillMaxWidth()) { Text("Practise (${g.drills.size} questions)") }
                OutlinedButton({ vm.complete(key, 10) }, enabled = key !in learned, modifier = Modifier.fillMaxWidth()) {
                    Text(if (key in learned) "Studied ✓" else "Mark as studied +10 XP")
                }
            }
        }
    }
}

@Composable
fun AdjectivesScreen(vm: AppViewModel, p: Profile) {
    if (Content.adjectives.isEmpty()) { Text("No adjective data found.", Modifier.padding(16.dp)); return }
    val tts = rememberTts()
    val learned by vm.learned.collectAsState(initial = emptyList())
    val si = p.nativeLang == "Sinhala"
    var sel by remember { mutableStateOf(Content.adjectives[0]) }
    val key = "a:${sel.jp}"
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(sel.jp, fontSize = 32.sp, color = MaterialTheme.colorScheme.primary)
                        if (sel.kana != sel.jp) Text(sel.kana, fontSize = 16.sp)
                        Text(if (si) sel.si else sel.en)
                        Text(if (sel.type == "i") "い-adjective" else "な-adjective", fontSize = 12.sp)
                    }
                    TextButton({ tts.say(sel.kana) }) { Text("Listen") }
                }
                adjFormNames.forEachIndexed { k, name ->
                    val w = adjForm(sel.jp, sel.type, k); val r = adjForm(sel.kana, sel.type, k)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(name, Modifier.width(100.dp), fontSize = 12.sp)
                        Text(if (w == r) w else "$w ($r)", Modifier.weight(1f))
                        TextButton({ tts.say(r) }) { Text("▶") }
                    }
                }
                Button({ vm.complete(key, 5) }, enabled = key !in learned) { Text(if (key in learned) "Learned ✓" else "Mark learned +5 XP") }
            }
        }
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(GridCells.Adaptive(96.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Content.adjectives.size) { i ->
                val a = Content.adjectives[i]; val done = "a:${a.jp}" in learned
                Box(Modifier.clip(RoundedCornerShape(12.dp))
                    .background(if (done) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { sel = a; tts.say(a.kana) }.padding(10.dp), contentAlignment = Alignment.Center) {
                    Text(a.jp, fontSize = 17.sp, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
