package com.nihongoforge.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class Kanji(val ch: String, val kana: String, val romaji: String, val en: String, val si: String, val strokes: Int, val ex: String = "")
val kanjiList: List<Kanji> get() = Content.kanji

data class Num(val value: String, val kanji: String, val reading: String, val romaji: String)
data class NumGroup(val title: String, val items: List<Num>)
val numGroups = listOf(
    NumGroup("Numbers", listOf(
        Num("0", "零", "れい", "rei"), Num("1", "一", "いち", "ichi"), Num("2", "二", "に", "ni"), Num("3", "三", "さん", "san"),
        Num("4", "四", "よん", "yon"), Num("5", "五", "ご", "go"), Num("6", "六", "ろく", "roku"), Num("7", "七", "なな", "nana"),
        Num("8", "八", "はち", "hachi"), Num("9", "九", "きゅう", "kyū"), Num("10", "十", "じゅう", "jū"),
        Num("20", "二十", "にじゅう", "nijū"), Num("50", "五十", "ごじゅう", "gojū"), Num("100", "百", "ひゃく", "hyaku"),
        Num("1000", "千", "せん", "sen"), Num("10000", "一万", "いちまん", "ichiman"))),
    NumGroup("Prices (yen)", listOf(
        Num("¥100", "百円", "ひゃくえん", "hyaku en"), Num("¥500", "五百円", "ごひゃくえん", "gohyaku en"),
        Num("¥1,000", "千円", "せんえん", "sen en"), Num("¥10,000", "一万円", "いちまんえん", "ichiman en"))),
    NumGroup("Time", listOf(
        Num("1:00", "一時", "いちじ", "ichiji"), Num("3:00", "三時", "さんじ", "sanji"), Num("4:00", "四時", "よじ", "yoji"),
        Num("7:00", "七時", "しちじ", "shichiji"), Num("9:00", "九時", "くじ", "kuji"), Num("7:30", "七時半", "しちじはん", "shichiji han")))
)
val numTotal = numGroups.sumOf { it.items.size }

fun numberQuestions(): List<Q> = numGroups.flatMap { g -> g.items.map { it to g } }.shuffled().take(8).map { (n, g) ->
    val wrong = g.items.map { it.value }.filter { it != n.value }.shuffled().take(3)
    Q("🔊", n.value, (wrong + n.value).shuffled(), n.reading)
}

fun kanjiQuestions(si: Boolean): List<Q> {
    fun m(k: Kanji) = if (si) k.si else k.en
    return kanjiList.shuffled().take(10).map { k ->
        val wrong = kanjiList.map { m(it) }.filter { it != m(k) }.distinct().shuffled().take(3)
        Q(k.ch, m(k), (wrong + m(k)).shuffled())
    }
}

@Composable
fun LearnScreen(vm: AppViewModel, p: Profile) {
    var sec by remember { mutableIntStateOf(-1) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(sec == -1, { sec = -1 }, { Text("All") })
            FilterChip(sec == 11, { sec = 11 }, { Text("හෝඩිය") })
            FilterChip(sec == 9, { sec = 9 }, { Text("Course") })
            FilterChip(sec == 0, { sec = 0 }, { Text("かな") })
            FilterChip(sec == 1, { sec = 1 }, { Text("漢字") })
            FilterChip(sec == 2, { sec = 2 }, { Text("Numbers") })
            FilterChip(sec == 3, { sec = 3 }, { Text("Lessons") })
            FilterChip(sec == 4, { sec = 4 }, { Text("Words") })
            FilterChip(sec == 5, { sec = 5 }, { Text("Verbs") })
            FilterChip(sec == 6, { sec = 6 }, { Text("Adjectives") })
            FilterChip(sec == 7, { sec = 7 }, { Text("Grammar") })
            FilterChip(sec == 10, { sec = 10 }, { Text("Particles") })
            FilterChip(sec == 8, { sec = 8 }, { Text("Manners") })
        }
        Box(Modifier.weight(1f)) {
            when (sec) { -1 -> CategoryGrid(vm) { sec = it }; 11 -> HodiyaScreen(vm); 0 -> KanaScreen(vm); 1 -> KanjiScreen(vm, p); 2 -> NumbersScreen(vm); 3 -> LessonsScreen(vm, p); 4 -> WordsScreen(vm, p); 5 -> VerbsScreen(vm, p); 6 -> AdjectivesScreen(vm, p); 7 -> GrammarScreen(vm, p); 9 -> CourseScreen(vm, p); 10 -> GrammarScreen(vm, p, Content.particles, "pt", "Particles"); else -> MannersScreen(vm, p) }
        }
    }
}

@Composable
fun TraceDialog(ch: String, onClose: () -> Unit) {
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var cur by remember { mutableStateOf<List<Offset>>(emptyList()) }
    val ink = MaterialTheme.colorScheme.primary
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClose) { Text("Done") } },
        dismissButton = { TextButton({ strokes.clear(); cur = emptyList() }) { Text("Clear") } },
        title = { Text("Trace: $ch") },
        text = {
            Box(Modifier.size(280.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                Text(ch, fontSize = 200.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f), modifier = Modifier.align(Alignment.Center))
                Canvas(Modifier.fillMaxSize().pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { o -> cur = listOf(o) },
                        onDragEnd = { strokes.add(cur); cur = emptyList() },
                        onDragCancel = { cur = emptyList() }
                    ) { change, _ -> change.consume(); cur = cur + change.position }
                }) {
                    (strokes.toList() + listOf(cur)).forEach { s ->
                        for (i in 1 until s.size) drawLine(ink, s[i - 1], s[i], strokeWidth = 14f, cap = StrokeCap.Round)
                    }
                }
            }
        }
    )
}

@Composable
fun KanjiScreen(vm: AppViewModel, p: Profile) {
    val tts = rememberTts()
    val learned by vm.learned.collectAsState(initial = emptyList())
    val si = p.nativeLang == "Sinhala"
    var sel by remember { mutableStateOf(kanjiList[0]) }
    var trace by remember { mutableStateOf(false) }
    val key = "k:${sel.ch}"
    if (trace) TraceDialog(sel.ch) { trace = false }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(sel.ch, fontSize = 72.sp, color = MaterialTheme.colorScheme.primary)
                Text("${sel.kana} (${sel.romaji}) · ${sel.strokes} strokes")
                Text(if (si) sel.si else sel.en, fontSize = 18.sp)
                if (sel.ex.isNotBlank()) Text("e.g. ${sel.ex}", fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ tts.say(sel.kana) }) { Text("Listen") }
                    OutlinedButton({ trace = true }) { Text("Trace") }
                }
                Button({ vm.complete(key, 10) }, enabled = key !in learned) { Text(if (key in learned) "Learned ✓" else "Mark learned +10 XP") }
            }
        }
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(GridCells.Adaptive(64.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(kanjiList.size) { i ->
                val k = kanjiList[i]; val done = "k:${k.ch}" in learned
                Box(Modifier.clip(RoundedCornerShape(12.dp))
                    .background(if (done) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { sel = k; tts.say(k.kana) }.padding(12.dp), contentAlignment = Alignment.Center) {
                    Text(k.ch, fontSize = 30.sp, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
fun NumbersScreen(vm: AppViewModel) {
    val tts = rememberTts()
    val learned by vm.learned.collectAsState(initial = emptyList())
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        numGroups.forEach { g ->
            item { Text(g.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp)) }
            items(g.items) { n ->
                val key = "n:${n.value}"
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(n.value, fontSize = 24.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(88.dp))
                        Column(Modifier.weight(1f)) { Text("${n.kanji}  ·  ${n.reading}", fontSize = 18.sp); Text(n.romaji, fontSize = 13.sp) }
                        TextButton({ tts.say(n.reading) }) { Text("Listen") }
                        TextButton({ vm.complete(key, 5) }, enabled = key !in learned) { Text(if (key in learned) "✓" else "+5 XP") }
                    }
                }
            }
        }
    }
}
