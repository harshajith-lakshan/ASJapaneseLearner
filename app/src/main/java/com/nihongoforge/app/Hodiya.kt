package com.nihongoforge.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val ROWS = """ස්වර (a i u e o)|あ a අ,い i ඉ,う u උ,え e එ,お o ඔ
K පේළිය|か ka ක,き ki කි,く ku කු,け ke කෙ,こ ko කො
S පේළිය|さ sa ස,し shi ෂි,す su සු,せ se සෙ,そ so සො
T පේළිය|た ta ත,ち chi චි,つ tsu ත්සු,て te තෙ,と to තො
N පේළිය|な na න,に ni නි,ぬ nu නු,ね ne නෙ,の no නො
H පේළිය|は ha හ,ひ hi හි,ふ fu ෆු,へ he හෙ,ほ ho හො
M පේළිය|ま ma ම,み mi මි,む mu මු,め me මෙ,も mo මො
Y පේළිය|や ya ය,ゆ yu යු,よ yo යො
R පේළිය|ら ra ර,り ri රි,る ru රු,れ re රෙ,ろ ro රො
W සහ N|わ wa ව,を wo ඔ,ん n න්
G (゛ ලකුණ)|が ga ග,ぎ gi ගි,ぐ gu ගු,げ ge ගෙ,ご go ගො
Z (゛ ලකුණ)|ざ za සා (z),じ ji ජි,ず zu සු (z),ぜ ze සෙ (z),ぞ zo සො (z)
D (゛ ලකුණ)|だ da ද,ぢ ji ජි,づ zu සු (z),で de දෙ,ど do දො
B (゛ ලකුණ)|ば ba බ,び bi බි,ぶ bu බු,べ be බෙ,ぼ bo බො
P (゜ ලකුණ)|ぱ pa ප,ぴ pi පි,ぷ pu පු,ぺ pe පෙ,ぽ po පො
සංයුක්ත අකුරු 1|きゃ kya ක්‍ය,きゅ kyu ක්‍යු,きょ kyo ක්‍යො,しゃ sha ෂ,しゅ shu ෂු,しょ sho ෂො
සංයුක්ත අකුරු 2|ちゃ cha ච,ちゅ chu චු,ちょ cho චො,にゃ nya ඤ,にゅ nyu න්‍යු,にょ nyo න්‍යො
සංයුක්ත අකුරු 3|ひゃ hya හ්‍ය,みゃ mya ම්‍ය,りゃ rya ර්‍ය,ぎゃ gya ග්‍ය,じゃ ja ජ,びゃ bya බ්‍ය"""

private data class Letter(val ch: String, val romaji: String, val si: String)
private data class Step(val id: String, val title: String, val letters: List<Letter>)

// Katakana sits 0x60 above hiragana in Unicode, so both scripts share one table.
private fun steps(kata: Boolean) = ROWS.lines().mapIndexed { n, line ->
    val (title, body) = line.split("|")
    Step("hodiya:${if (kata) "k" else "h"}$n", title, body.split(",").map {
        val (ch, r, si) = it.split(" ", limit = 3)
        Letter(if (kata) ch.map { c -> c + 0x60 }.joinToString("") else ch, r, si)
    })
}

@Composable
fun HodiyaScreen(vm: AppViewModel) {
    val learned by vm.learned.collectAsState(initial = emptyList())
    val tts = rememberTts()
    var kata by remember { mutableStateOf(false) }
    var step by remember { mutableStateOf<Step?>(null) }
    var quiz by remember { mutableStateOf(false) }
    val list = remember(kata) { steps(kata) }
    val s = step

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (s == null) {
            Text("හෝඩියෙන් පටන් ගමු", style = MaterialTheme.typography.headlineSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(!kata, { kata = false }, { Text("Hiragana") })
                FilterChip(kata, { kata = true }, { Text("Katakana") })
            }
            val done = list.count { it.id in learned }
            Text("පාඩම් $done / ${list.size} ඉවරයි")
            LinearProgressIndicator(progress = { done / list.size.toFloat() }, modifier = Modifier.fillMaxWidth())
            list.forEachIndexed { n, l ->
                Card(onClick = { step = l; quiz = false }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("${if (l.id in learned) "✅" else "🌸"} පාඩම ${n + 1}: ${l.title}", style = MaterialTheme.typography.titleMedium)
                        Text(l.letters.joinToString("  ") { it.ch }, fontSize = 20.sp)
                    }
                }
            }
        } else if (!quiz) {
            Text(s.title, style = MaterialTheme.typography.headlineSmall)
            Text("අකුරක් තට්ටු කර ශබ්දය අහන්න.")
            s.letters.forEach { c ->
                Card(onClick = { tts.say(c.ch) }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        Text(c.ch, fontSize = 40.sp)
                        Column { Text(c.romaji, fontSize = 20.sp); Text("${c.si}  🔊") }
                    }
                }
            }
            Button({ quiz = true }, Modifier.fillMaxWidth()) { Text("පරීක්ෂණය කරන්න") }
            OutlinedButton({ step = null }, Modifier.fillMaxWidth()) { Text("පාඩම් ලැයිස්තුවට") }
        } else {
            val order = remember(s.id) { s.letters.shuffled() }
            var i by remember(s.id) { mutableIntStateOf(0) }
            var score by remember(s.id) { mutableIntStateOf(0) }
            if (i < order.size) {
                val q = order[i]
                val options = remember(i) { (s.letters.map { it.romaji }.distinct().filter { it != q.romaji }.shuffled().take(3) + q.romaji).shuffled() }
                Text("ප්‍රශ්නය ${i + 1} / ${order.size}")
                Text(q.ch, fontSize = 72.sp)
                options.forEach { o -> Button({ if (o == q.romaji) score++; i++ }, Modifier.fillMaxWidth()) { Text(o) } }
            } else {
                val pass = score * 5 >= order.size * 4
                LaunchedEffect(Unit) { if (pass && s.id !in learned) vm.markLearned(s.id) }
                Text("ලකුණු: $score / ${order.size}", fontSize = 28.sp)
                Text(if (pass) "හොඳයි! පාඩම ඉවරයි 🎉" else "80% ක් ඕනේ. ආයෙ බලලා උත්සාහ කරන්න.")
                Button({ quiz = false; if (pass) step = null }, Modifier.fillMaxWidth()) { Text(if (pass) "ඊළඟ පාඩමට" else "ආයෙ බලන්න") }
            }
        }
    }
}
