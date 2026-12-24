package com.nihongoforge.app

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

object Cloud {
    val auth: FirebaseAuth get() = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore get() = FirebaseFirestore.getInstance()
    val uid: String? get() = auth.currentUser?.uid

    suspend fun signIn(e: String, p: String) { auth.signInWithEmailAndPassword(e, p).await() }
    suspend fun register(e: String, p: String) { auth.createUserWithEmailAndPassword(e, p).await() }
    suspend fun reset(e: String) { auth.sendPasswordResetEmail(e).await() }
    fun signOut() = auth.signOut()

    suspend fun google(ctx: Context) {
        val id = ctx.resources.getIdentifier("default_web_client_id", "string", ctx.packageName)
        if (id == 0) throw IllegalStateException("Google Sign-In is not set up yet. Add your SHA-1 in Firebase and download google-services.json again (see FIREBASE_SETUP.md).")
        val opt = GetGoogleIdOption.Builder().setFilterByAuthorizedAccounts(false).setServerClientId(ctx.getString(id)).build()
        val req = GetCredentialRequest.Builder().addCredentialOption(opt).build()
        val res = CredentialManager.create(ctx).getCredential(ctx, req)
        val token = GoogleIdTokenCredential.createFrom(res.credential.data).idToken
        auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
    }

    suspend fun pull(): Map<String, Any>? {
        val u = uid ?: return null
        return db.collection("users").document(u).get().await().data
    }
    suspend fun push(m: Map<String, Any>) {
        val u = uid ?: return
        db.collection("users").document(u).set(m).await()
    }
    suspend fun deleteAccount() {
        val u = auth.currentUser ?: return
        db.collection("users").document(u.uid).delete().await()
        db.collection("leaderboard").document(u.uid).delete().await()
        u.delete().await()
    }
    suspend fun pushBoard(name: String, xp: Int) {
        val u = uid ?: return
        db.collection("leaderboard").document(u).set(mapOf("name" to name, "xp" to xp)).await()
    }
    suspend fun topBoard(): List<Pair<String, Int>> =
        db.collection("leaderboard").orderBy("xp", Query.Direction.DESCENDING).limit(10).get().await().documents
            .map { (it.getString("name") ?: "?") to (it.getLong("xp") ?: 0L).toInt() }
}
