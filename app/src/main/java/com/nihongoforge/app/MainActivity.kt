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

private val Red = Color(0xFFE85D75)
private val Navy = Color(0xFF252525)
private val Pink = Color(0xFFFFF0F2)
private val Light = lightColorScheme(primary = Red, onPrimary = Color.White, secondary = Color(0xFFFFB84D),
    secondaryContainer = Color(0xFFFFD9DF), background = Color(0xFFF8F7F2), onBackground = Navy,
    surface = Color(0xFFF8F7F2), onSurface = Navy, surfaceVariant = Pink, surfaceContainerHighest = Color.White)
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
    var review by remember { mutableStateOf(false) }
    Scaffold(bottomBar = {
        NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest) {
            listOf("Home" to Icons.Filled.Home, "Learn" to Icons.Filled.Edit, "Practice" to Icons.Filled.PlayArrow,
                "Progress" to Icons.Filled.Star, "Profile" to Icons.Filled.Person).forEachIndexed { n, (name, icon) ->
                NavigationBarItem(tab == n, { tab = n }, { Icon(icon, null) }, label = { Text(name) })
            }
        }
    }) { pad ->
        androidx.compose.animation.Crossfade(tab, Modifier.padding(pad), label = "tab") { t ->
            when (t) {
                0 -> Home(vm, p) { tab = it }
                1 -> LearnScreen(vm, p)
                2 -> Column {
                    Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(!review, { review = false }, { Text("🎮 Games & quiz") })
                        FilterChip(review, { review = true }, { Text("🔁 Review") })
                    }
                    if (review) ReviewScreen(vm, p) else QuizScreen(vm, p)
                }
                3 -> ProgressScreen(vm, p)
                else -> ProfileScreen(vm, p, onSignIn) { tab = 3 }
            }
        }
    }
}

@Composable
fun Stat(label: String, value: String, m: Modifier) {
    Card(m) { Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium); Text(label, fontSize = 12.sp)
    } }
}

