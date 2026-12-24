package com.nihongoforge.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** Flip two cards to pair a kana with its romaji. */
@Composable
fun KanaMemoryGame(vm: AppViewModel, onExit: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    val cards = remember(round) {
        (if (round % 2 == 0) hiragana else katakana).shuffled().take(8)
            .flatMap { listOf(it.ch to it.romaji, it.romaji to it.romaji) }.shuffled()
    }
    var open by remember(round) { mutableStateOf(listOf<Int>()) }
    var found by remember(round) { mutableStateOf(setOf<Int>()) }
    var misses by remember(round) { mutableIntStateOf(0) }
    val done = found.size == cards.size

    LaunchedEffect(open) {
        if (open.size == 2) {
            if (cards[open[0]].second == cards[open[1]].second) found = found + open
            else { delay(900); misses++ }
            open = emptyList()
        }
    }
    LaunchedEffect(done) {
        if (done) { vm.saveResult("Kana memory", (8 - misses).coerceAtLeast(0), 8); vm.addXp(10) }
    }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("🃏 Kana memory", style = MaterialTheme.typography.headlineSmall)
        Text("Pairs: ${found.size / 2} / 8 · Misses: $misses")
        cards.indices.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { n ->
                    val shown = n in open || n in found
                    Card(onClick = { if (!shown && open.size < 2) open = open + n }, modifier = Modifier.weight(1f).fillMaxHeight(),
                        colors = CardDefaults.cardColors(containerColor = if (shown) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary)) {
                        Box(Modifier.fillMaxSize(), Alignment.Center) {
                            Text(if (shown) cards[n].first else "🌸", fontSize = 26.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
        if (done) Button({ round++ }, Modifier.fillMaxWidth()) { Text("+10 XP · Play again") }
        OutlinedButton(onExit, Modifier.fillMaxWidth()) { Text("Back to menu") }
    }
}
