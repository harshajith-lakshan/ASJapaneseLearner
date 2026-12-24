package com.nihongoforge.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AuthScreen(vm: AppViewModel, onSkip: () -> Unit) {
    val ctx = LocalContext.current
    var email by remember { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }
    var register by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    val done: (String?) -> Unit = { busy = false; msg = it }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(R.drawable.logo), null, Modifier.size(96.dp).clip(RoundedCornerShape(12.dp)))
        Text("AS Japanese Learner", fontSize = 24.sp, color = MaterialTheme.colorScheme.primary)
        Text(if (register) "Create your account" else "Sign in to sync your progress", modifier = Modifier.padding(bottom = 16.dp))
        OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(pw, { pw = it }, label = { Text("Password (6+ characters)") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        msg?.let { Text(it, color = if (it.startsWith("Password reset")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp)) }
        Button({
            busy = true; msg = null
            if (register) vm.register(email.trim(), pw, done) else vm.signIn(email.trim(), pw, done)
        }, enabled = !busy && email.isNotBlank() && pw.length >= 6, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
            if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text(if (register) "Create account" else "Sign in")
        }
        TextButton({ register = !register; msg = null }) { Text(if (register) "I already have an account" else "Create a new account") }
        TextButton({
            if (email.isBlank()) msg = "Enter your email first" else { busy = true; vm.resetPassword(email.trim()) { done(it ?: "Password reset email sent") } }
        }, enabled = !busy) { Text("Forgot password?") }
        OutlinedButton({ busy = true; msg = null; vm.google(ctx, done) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Continue with Google") }
        TextButton(onSkip) { Text("Skip for now (progress stays on this device)") }
    }
}

@Composable
fun SettingsScreen(vm: AppViewModel, p: Profile, onSignIn: () -> Unit) {
    val user by vm.user.collectAsState()
    val syncing by vm.syncing.collectAsState()
    val syncMsg by vm.syncMsg.collectAsState()
    var confirm by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp)) {
        Text("Settings", style = MaterialTheme.typography.headlineSmall)
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Dark mode", Modifier.weight(1f)); Switch(p.dark, { vm.setDark(it) })
        }
        Text("Explanations in: ${p.nativeLang}"); Text("Level: ${p.level}"); Text("Goal: ${p.goal}")
        HorizontalDivider(Modifier.padding(vertical = 16.dp))
        Text("Reminders", style = MaterialTheme.typography.titleMedium)
        ReminderSection()
        HorizontalDivider(Modifier.padding(vertical = 16.dp))
        Text("Account", style = MaterialTheme.typography.titleMedium)
        val u = user
        if (u == null) {
            Text("You are using the app without an account. Sign in to back up and sync your progress.", modifier = Modifier.padding(vertical = 8.dp))
            Button(onSignIn) { Text("Sign in / Create account") }
        } else {
            Text("Signed in as $u", modifier = Modifier.padding(top = 8.dp))
            Text(if (syncing) "Syncing…" else syncMsg)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                OutlinedButton({ vm.sync() }, enabled = !syncing) { Text("Sync now") }
                OutlinedButton({ vm.signOut() }) { Text("Sign out") }
            }
            TextButton({ confirm = true }) { Text("Delete account", color = MaterialTheme.colorScheme.error) }
            err?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Delete account?") },
        text = { Text("This permanently deletes your account and your cloud data. Progress on this device is kept. If asked, sign in again first.") },
        confirmButton = { TextButton({ confirm = false; vm.deleteAccount { err = it } }) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton({ confirm = false }) { Text("Cancel") } }
    )
}
