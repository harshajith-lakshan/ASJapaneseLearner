package com.nihongoforge.app

import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Content.load(this)
        setContent { val vm: AppViewModel = viewModel(); App(vm) }
    }
}

private val Red = Color(0xFFE84B5B)
private val Navy = Color(0xFF20243A)
private val Pink = Color(0xFFFFF0F2)
private val Light = lightColorScheme(primary = Red, onPrimary = Color.White, secondary = Navy,
    secondaryContainer = Color(0xFFFFD9DF), background = Color(0xFFFAFAFC), onBackground = Navy,
    surface = Color(0xFFFAFAFC), onSurface = Navy, surfaceVariant = Pink, surfaceContainerHighest = Color.White)
private val Dark = darkColorScheme(primary = Color(0xFFFF7A88), secondary = Color(0xFFFFC857),
    background = Color(0xFF151725), surface = Color(0xFF151725), surfaceVariant = Color(0xFF2A2D42),
    surfaceContainerHighest = Color(0xFF23263A))
private val Soft = Shapes(small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(28.dp))

@Composable
fun App(vm: AppViewModel) {
    val list by vm.profiles.collectAsState(initial = null)
    val p = list?.firstOrNull()
    val user by vm.user.collectAsState()
    val syncing by vm.syncing.collectAsState()
    var skip by remember { mutableStateOf(false) }
    var showAuth by remember { mutableStateOf(false) }
    LaunchedEffect(user) { if (user != null) showAuth = false }
    MaterialTheme(colorScheme = if (p?.dark ?: false) Dark else Light, shapes = Soft) {
        Surface(Modifier.fillMaxSize()) {
            when {
                list == null -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
                p == null && user == null && !skip -> AuthScreen(vm) { skip = true }
                p == null && syncing -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
                p == null -> Onboarding(vm)
                showAuth -> AuthScreen(vm) { showAuth = false }
                else -> Main(vm, p) { showAuth = true }
            }
        }
    }
}

@Composable
fun Choice(title: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
    options.forEach { o ->
        Row(Modifier.fillMaxWidth().clickable { onSelect(o) }, verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = o == selected, onClick = { onSelect(o) }); Text(o)
        }
    }
}

@Composable
fun Onboarding(vm: AppViewModel) {
    var nat by remember { mutableStateOf("English") }
    var lvl by remember { mutableStateOf("Complete beginner") }
    var goal by remember { mutableStateOf("Live and work in Japan") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(R.drawable.logo), null, Modifier.size(96.dp).clip(RoundedCornerShape(12.dp)))
        Text("AS Japanese Learner", fontSize = 24.sp, color = MaterialTheme.colorScheme.primary)
        Text("日本語へようこそ", fontSize = 18.sp)
        Text("Set up your Japanese learning path")
        Choice("I explain in", listOf("Sinhala", "English", "Hindi", "Urdu", "Bengali", "Nepali"), nat) { nat = it }
        Choice("My level", listOf("Complete beginner", "N5", "N4", "N3 or higher"), lvl) { lvl = it }
        Choice("My goal", listOf("Live and work in Japan", "Study", "Travel", "Culture and hobby"), goal) { goal = it }
        Button(onClick = { vm.onboard(nat, lvl, goal) }, modifier = Modifier.fillMaxWidth().padding(top = 24.dp)) { Text("Start learning") }
    }
}

@Composable
fun Main(vm: AppViewModel, p: Profile, onSignIn: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    Scaffold(bottomBar = {
        NavigationBar(containerColor = Red) {
            val nc = NavigationBarItemDefaults.colors(selectedIconColor = Red, indicatorColor = Color.White,
                selectedTextColor = Color.White, unselectedIconColor = Color.White, unselectedTextColor = Color.White)
            NavigationBarItem(tab == 0, { tab = 0 }, { Icon(Icons.Filled.Home, null) }, label = { Text("Home") }, colors = nc)
            NavigationBarItem(tab == 1, { tab = 1 }, { Icon(Icons.Filled.Edit, null) }, label = { Text("Learn") }, colors = nc)
            NavigationBarItem(tab == 2, { tab = 2 }, { Icon(Icons.Filled.Refresh, null) }, label = { Text("Review") }, colors = nc)
            NavigationBarItem(tab == 3, { tab = 3 }, { Icon(Icons.Filled.Star, null) }, label = { Text("Quiz") }, colors = nc)
            NavigationBarItem(tab == 4, { tab = 4 }, { Icon(Icons.Filled.Settings, null) }, label = { Text("Settings") }, colors = nc)
        }
    }) { pad ->
        Box(Modifier.padding(pad)) {
            when (tab) {
                0 -> Home(vm, p) { tab = it }
                1 -> LearnScreen(vm, p)
                2 -> ReviewScreen(vm, p)
                3 -> QuizScreen(vm, p)
                else -> SettingsScreen(vm, p, onSignIn)
            }
        }
    }
}

@Composable
fun Home(vm: AppViewModel, p: Profile, open: (Int) -> Unit) {
    val learned by vm.learned.collectAsState(initial = emptyList())
    val todayXp = if (p.lastDay == today()) p.todayXp else 0
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xFFFFC2CF), Color(0xFFFFE6EB)))).padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(R.drawable.logo), null, Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)))
                Spacer(Modifier.weight(1f)); Text("🌸 ⛩️ 🗻", fontSize = 32.sp)
            }
            Text("こんにちは! 👋", fontSize = 30.sp, color = Navy)
            Text("Level: ${p.level} · Goal: ${p.goal}", color = Navy)
        }
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat("XP", "⭐ ${p.xp}", Modifier.weight(1f))
            Stat("Day streak", "🔥 ${if (p.lastDay >= today() - 1) p.streak else 0}", Modifier.weight(1f))
            Stat("Kana", "👑 ${learned.count { it in kanaSet }}/${hiragana.size + katakana.size}", Modifier.weight(1f))
        }
        Column(Modifier.padding(horizontal = 16.dp)) {
            Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) {
                Text("🎯 Daily goal: $todayXp / $DAILY_GOAL_XP XP", style = MaterialTheme.typography.titleMedium)
                LinearProgressIndicator(progress = { (todayXp / DAILY_GOAL_XP.toFloat()).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(10.dp).clip(RoundedCornerShape(8.dp)))
            } }
            Card(onClick = { open(1) }, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                Text("Continue learning  ›", fontSize = 22.sp, color = Color.White,
                    modifier = Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Navy, Red))).padding(horizontal = 20.dp, vertical = 32.dp))
            }
            Text("⚡ Quick access", style = MaterialTheme.typography.titleMedium)
            Row(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("あ\nLessons" to 1, "🔁\nReview" to 2, "🎮\nGames" to 3).forEachIndexed { n, (label, t) ->
                    Card(onClick = { open(t) }, modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = listOf(Color(0xFFFFC2CF), Color(0xFFBBDDFB), Color(0xFFFFE0A3))[n], contentColor = Navy)) {
                        Text(label, fontSize = 18.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp))
                    }
                }
            }
            Text("Lessons completed: ${learned.count { it.startsWith("lesson:") }} / ${lessons.size}", modifier = Modifier.padding(bottom = 8.dp))
            Text("Kanji: ${learned.count { it.startsWith("k:") }} / ${kanjiList.size} · Numbers: ${learned.count { it.startsWith("n:") }} / $numTotal", modifier = Modifier.padding(bottom = 8.dp))
            Text("Words: ${learned.count { it.startsWith("w:") }} / ${Content.words.size} · Verbs: ${learned.count { it.startsWith("v:") }} / ${Content.verbs.size} · Manners: ${learned.count { it.startsWith("m:") }} / ${Content.manners.size}", modifier = Modifier.padding(bottom = 8.dp))
            Text("Grammar: ${learned.count { it.startsWith("g:") }} / ${Content.grammar.size} · Adjectives: ${learned.count { it.startsWith("a:") }} / ${Content.adjectives.size} · Particles: ${learned.count { it.startsWith("pt:") }} / ${Content.particles.size}", modifier = Modifier.padding(bottom = 8.dp))
            Text("Course lessons: ${learned.count { it.startsWith("course:") }} / ${Content.course.size}", modifier = Modifier.padding(bottom = 8.dp))
            Gamification(vm, p)
        }
    }
}

@Composable
fun Stat(label: String, value: String, m: Modifier) {
    Card(m) { Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium); Text(label, fontSize = 12.sp)
    } }
}

