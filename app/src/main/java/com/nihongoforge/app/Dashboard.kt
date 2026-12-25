package com.nihongoforge.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Fuji, sun, torii and petals, drawn in code so no image files are needed. */
@Composable
private fun Scene() {
    Canvas(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFFFFE4E9))) {
        val w = size.width; val h = size.height
        fun tri(color: Color, a: Offset, b: Offset, c: Offset) =
            drawPath(Path().apply { moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); close() }, color)
        drawCircle(Color(0xFFE85D75), h * .22f, Offset(w * .78f, h * .3f))
        tri(Color(0xFF6F7FB5), Offset(w * .2f, h), Offset(w * .5f, h * .25f), Offset(w * .8f, h))
        tri(Color.White, Offset(w * .41f, h * .475f), Offset(w * .5f, h * .25f), Offset(w * .59f, h * .475f))
        val red = Color(0xFFC93A4A)
        drawRect(red, Offset(w * .06f, h * .48f), Size(w * .22f, h * .07f))
        drawRect(red, Offset(w * .08f, h * .62f), Size(w * .18f, h * .04f))
        listOf(.1f, .22f).forEach { drawRect(red, Offset(w * it, h * .5f), Size(w * .025f, h * .5f)) }
        listOf(.34f to .15f, .66f to .12f, .92f to .66f, .86f to .85f, .03f to .2f).forEach { (x, y) ->
            drawCircle(Color(0xFFFF9DB0), h * .035f, Offset(w * x, h * y))
        }
    }
}

@Composable
private fun Page(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), content = content)

@Composable
private fun Stats3(p: Profile) = Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
    Stat("Day streak", "🔥 ${if (p.lastDay >= today() - 1) p.streak else 0}", Modifier.weight(1f))
    Stat("XP", "⭐ ${p.xp}", Modifier.weight(1f))
    Stat("Level", "👑 ${levelOf(p.xp)}", Modifier.weight(1f))
}

@Composable
fun Home(vm: AppViewModel, p: Profile, open: (Int) -> Unit) {
    val learned by vm.learned.collectAsState(initial = emptyList())
    val xp = if (p.lastDay == today()) p.todayXp else 0
    Page {
        Text("こんにちは! 👋", fontSize = 28.sp)
        Text("අද ටිකක් ඉගෙන ගමු. Goal: ${p.goal}")
        Scene()
        Stats3(p)
        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) {
            Text("🎯 Daily goal: $xp / $DAILY_GOAL_XP XP", style = MaterialTheme.typography.titleMedium)
            LinearProgressIndicator(progress = { (xp / DAILY_GOAL_XP.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(10.dp))
        } }
        Button({ open(1) }, Modifier.fillMaxWidth().height(56.dp)) { Text("Continue learning", fontSize = 18.sp) }
        Text("Recommended lessons", style = MaterialTheme.typography.titleMedium)
        lessons.filter { "lesson:${it.id}" !in learned }.take(3).forEach { l ->
            Card(onClick = { open(1) }, modifier = Modifier.fillMaxWidth()) {
                Text("🌸 ${l.title}\n${l.titleSi}", Modifier.padding(16.dp))
            }
        }
        OutlinedButton({ open(2) }, Modifier.fillMaxWidth()) { Text("🎮 Practice games") }
    }
}

private data class Cat(val icon: String, val name: String, val sec: Int, val prefix: String, val total: Int)

@Composable
fun CategoryGrid(vm: AppViewModel, open: (Int) -> Unit) {
    val learned by vm.learned.collectAsState(initial = emptyList())
    val cats = listOf(
        Cat("あ", "Hiragana", 11, "hodiya:h", 19), Cat("ア", "Katakana", 11, "hodiya:k", 19),
        Cat("漢", "Kanji", 1, "k:", kanjiList.size), Cat("📗", "Vocabulary", 4, "w:", Content.words.size),
        Cat("📜", "Grammar", 7, "g:", Content.grammar.size), Cat("🧩", "Particles", 10, "pt:", Content.particles.size),
        Cat("🏃", "Verbs", 5, "v:", Content.verbs.size), Cat("🎨", "Adjectives", 6, "a:", Content.adjectives.size))
    LazyVerticalGrid(GridCells.Adaptive(150.dp), Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(cats) { c ->
            val done = learned.count { it.startsWith(c.prefix) }
            val part = if (c.total > 0) (done / c.total.toFloat()).coerceIn(0f, 1f) else 0f
            Card(onClick = { open(c.sec) }) { Column(Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(c.icon, fontSize = 40.sp, color = MaterialTheme.colorScheme.primary)
                Text(c.name, style = MaterialTheme.typography.titleMedium)
                Text("Lv.${(part * 5).toInt() + 1} · ✅ $done / ${c.total}", fontSize = 12.sp)
                LinearProgressIndicator(progress = { part }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            } }
        }
    }
}

@Composable
fun ProgressScreen(vm: AppViewModel, p: Profile) {
    val st by vm.stats.collectAsState()
    val learned by vm.learned.collectAsState(initial = emptyList())
    Page {
        Text("Progress", style = MaterialTheme.typography.headlineSmall)
        Stats3(p)
        val week = (6 downTo 0).map { st.hist[today() - it] ?: 0 }
        val max = week.max().coerceAtLeast(1)
        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) {
            Text("XP, last 7 days (today on the right)")
            Row(Modifier.fillMaxWidth().height(130.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                week.forEach { v ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$v", fontSize = 11.sp)
                        Box(Modifier.fillMaxWidth().height((4 + 90f * v / max).dp).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.primary))
                    }
                }
            }
        } }
        Text("Completed: ${learned.size} items · Survival lessons ${learned.count { it.startsWith("lesson:") }} / ${lessons.size} · Course ${learned.count { it.startsWith("course:") }} / ${Content.course.size}")
        Gamification(vm, p)
    }
}

@Composable
fun ProfileScreen(vm: AppViewModel, p: Profile, onSignIn: () -> Unit, achievementsTab: () -> Unit) {
    var settings by remember { mutableStateOf(false) }
    if (settings) {
        Column {
            TextButton({ settings = false }) { Text("‹ Profile") }
            SettingsScreen(vm, p, onSignIn)
        }
    } else Page {
        val user by vm.user.collectAsState()
        Card(Modifier.fillMaxWidth()) { Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🌸", fontSize = 56.sp)
            Text(user ?: "Guest learner", style = MaterialTheme.typography.titleLarge)
            Text("Level ${levelOf(p.xp)} · ${levelName(levelOf(p.xp))} · ${p.level}")
        } }
        Stats3(p)
        Button(achievementsTab, Modifier.fillMaxWidth()) { Text("🏅 Achievements") }
        OutlinedButton({ settings = true }, Modifier.fillMaxWidth()) { Text("⚙️ Settings") }
    }
}
