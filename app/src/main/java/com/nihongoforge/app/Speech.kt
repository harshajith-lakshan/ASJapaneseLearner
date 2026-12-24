package com.nihongoforge.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

// ---------- pronunciation scoring (text match between target and what the recognizer heard)
data class Eval(val score: Int, val ok: BooleanArray)

fun normChar(c: Char): Char? {
    if (!c.isLetterOrDigit()) return null
    val l = c.lowercaseChar()
    return if (l in '\u30A1'..'\u30F6') l - 0x60 else l   // katakana -> hiragana
}

fun evaluate(target: String, said: String): Eval {
    val t = target.map { normChar(it) }
    val ti = t.indices.filter { t[it] != null }
    val s = said.mapNotNull { normChar(it) }
    val n = ti.size; val m = s.size
    val dp = Array(n + 1) { IntArray(m + 1) }
    for (i in 1..n) for (j in 1..m)
        dp[i][j] = if (t[ti[i - 1]] == s[j - 1]) dp[i - 1][j - 1] + 1 else maxOf(dp[i - 1][j], dp[i][j - 1])
    val matched = BooleanArray(n)
    var i = n; var j = m
    while (i > 0 && j > 0) {
        if (t[ti[i - 1]] == s[j - 1]) { matched[i - 1] = true; i--; j-- }
        else if (dp[i - 1][j] >= dp[i][j - 1]) i-- else j--
    }
    val ok = BooleanArray(target.length) { true }
    ti.forEachIndexed { k, idx -> ok[idx] = matched[k] }
    val denom = maxOf(n, m)
    return Eval(if (denom == 0) 0 else 100 * dp[n][m] / denom, ok)
}

fun verdict(score: Int) = when {
    score >= 85 -> "Excellent! 🎉"
    score >= 60 -> "Good. Listen again and try once more."
    else -> "Not quite. Listen first, then repeat slowly."
}

private fun errText(e: Int) = when (e) {
    SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Try again."
    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech heard. Tap and speak right away."
    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is needed."
    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer is busy. Try again."
    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT, SpeechRecognizer.ERROR_SERVER ->
        "Speech service unavailable. It may need internet or a downloaded Japanese voice pack."
    else -> "Speech recognition error ($e)."
}

// ---------- recognizer wrapper
class SpeechController(private val ctx: Context) {
    var listening by mutableStateOf(false)
    private var rec: SpeechRecognizer? = null

    fun start(onDone: (List<String>) -> Unit, onFail: (String) -> Unit) {
        stop()
        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) { onFail("Speech recognition is not available on this phone."); return }
        val r = SpeechRecognizer.createSpeechRecognizer(ctx); rec = r
        r.setRecognitionListener(object : RecognitionListener {
            override fun onResults(b: Bundle?) { listening = false; onDone(b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) ?: emptyList()) }
            override fun onError(e: Int) { listening = false; onFail(errText(e)) }
            override fun onReadyForSpeech(p: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(v: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(b: Bundle?) {}
            override fun onEvent(t: Int, b: Bundle?) {}
        })
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ja-JP")
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
        listening = true
        r.startListening(i)
    }

    fun stop() { rec?.destroy(); rec = null; listening = false }
}

@Composable
fun rememberSpeech(): SpeechController {
    val ctx = LocalContext.current
    val c = remember { SpeechController(ctx) }
    DisposableEffect(Unit) { onDispose { c.stop() } }
    return c
}

@Composable
fun rememberMicGate(): (() -> Unit, () -> Unit) -> Unit {
    val ctx = LocalContext.current
    var pending by remember { mutableStateOf<Pair<() -> Unit, () -> Unit>?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        pending?.let { if (ok) it.first() else it.second() }
        pending = null
    }
    return { go, denied ->
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) go()
        else { pending = go to denied; launcher.launch(Manifest.permission.RECORD_AUDIO) }
    }
}

// ---------- UI
@Composable
fun SpeakCard(target: String, modifier: Modifier = Modifier, onScore: ((Int) -> Unit)? = null) {
    val sc = rememberSpeech()
    val gate = rememberMicGate()
    var heard by remember(target) { mutableStateOf<String?>(null) }
    var ev by remember(target) { mutableStateOf<Eval?>(null) }
    var msg by remember(target) { mutableStateOf<String?>(null) }
    Column(modifier) {
        OutlinedButton({
            msg = null
            gate({
                sc.start({ list ->
                    if (list.isEmpty()) msg = "Didn't catch that. Try again."
                    else {
                        val best = list.map { it to evaluate(target, it) }.maxBy { it.second.score }
                        heard = best.first; ev = best.second; onScore?.invoke(best.second.score)
                    }
                }, { msg = it })
            }, { msg = "Microphone permission is needed to practise speaking." })
        }, enabled = !sc.listening) { Text(if (sc.listening) "🎤 Listening…" else "🎤 Speak") }
        msg?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
        ev?.let { e ->
            Text(buildAnnotatedString {
                target.forEachIndexed { i, ch -> withStyle(SpanStyle(color = if (e.ok[i]) Color(0xFF2E7D32) else Color(0xFFC62828))) { append(ch) } }
            }, fontSize = 20.sp, modifier = Modifier.padding(top = 8.dp))
            Text("Heard: ${heard ?: ""}", fontSize = 13.sp)
            Text("Score: ${e.score}% · ${verdict(e.score)}", fontSize = 13.sp)
        }
    }
}

@Composable
fun SpeakingQuiz(vm: AppViewModel, p: Profile, onExit: () -> Unit) {
    val tts = rememberTts()
    val si = p.nativeLang == "Sinhala"
    val items = remember { lessons.flatMap { it.phrases }.shuffled().take(5) }
    var i by remember { mutableIntStateOf(0) }
    var passes by remember { mutableIntStateOf(0) }
    var best by remember(i) { mutableIntStateOf(0) }
    if (i >= items.size) {
        LaunchedEffect(Unit) { vm.saveResult("Speaking", passes, items.size); if (passes > 0) vm.addXp(passes * 3) }
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("Passed: $passes / ${items.size}", fontSize = 28.sp); Text("+${passes * 3} XP")
            Button(onExit, Modifier.padding(top = 16.dp)) { Text("Back to menu") }
        }
        return
    }
    val ph = items[i]
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        Text("Say it! ${i + 1} / ${items.size} (70% to pass)")
        LinearProgressIndicator(progress = { i / items.size.toFloat() }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
        Text(ph.jp, fontSize = 28.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 12.dp))
        Text(ph.romaji, color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Text(if (si) ph.si else ph.en, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), textAlign = TextAlign.Center)
        OutlinedButton({ tts.say(ph.jp) }) { Text("Listen") }
        SpeakCard(ph.jp, Modifier.padding(top = 8.dp)) { best = maxOf(best, it) }
        Button({ if (best >= 70) passes++; i++ }, Modifier.fillMaxWidth().padding(top = 16.dp)) { Text(if (i == items.size - 1) "Finish" else "Next") }
    }
}
