package com.nihongoforge.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Entity data class Profile(
    @PrimaryKey val id: Int = 0,
    val nativeLang: String, val level: String, val goal: String,
    val dark: Boolean = false, val xp: Int = 0, val streak: Int = 0,
    val lastDay: Long = 0, val todayXp: Int = 0
)
@Entity data class Learned(@PrimaryKey val ch: String)
@Entity data class AiSession(@PrimaryKey(autoGenerate = true) val id: Long = 0, val scenario: String, val score: Int, val report: String, val day: Long)
@Entity data class QuizResult(@PrimaryKey(autoGenerate = true) val id: Long = 0, val quiz: String, val score: Int, val total: Int, val day: Long)

@Dao interface AppDao {
    @Query("SELECT * FROM Profile") fun profiles(): Flow<List<Profile>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun save(p: Profile)
    @Query("SELECT ch FROM Learned") fun learned(): Flow<List<String>>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun learn(l: Learned): Long
    @Query("SELECT * FROM QuizResult ORDER BY id DESC LIMIT 5") fun results(): Flow<List<QuizResult>>
    @Insert suspend fun addResult(r: QuizResult)
    @Query("SELECT * FROM AiSession ORDER BY id DESC LIMIT 10") fun sessions(): Flow<List<AiSession>>
    @Insert suspend fun addSession(s: AiSession)
    @Query("SELECT ch FROM Learned") suspend fun learnedOnce(): List<String>
    @Query("SELECT COUNT(*) FROM QuizResult") fun quizCount(): Flow<Int>
    @Query("SELECT COUNT(*) FROM QuizResult WHERE score = total") fun perfectCount(): Flow<Int>
}

@Database(entities = [Profile::class, Learned::class, QuizResult::class, AiSession::class], version = 3, exportSchema = false)
abstract class AppDb : RoomDatabase() { abstract fun dao(): AppDao }

val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `QuizResult` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `quiz` TEXT NOT NULL, `score` INTEGER NOT NULL, `total` INTEGER NOT NULL, `day` INTEGER NOT NULL)")
    }
}

val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `AiSession` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `scenario` TEXT NOT NULL, `score` INTEGER NOT NULL, `report` TEXT NOT NULL, `day` INTEGER NOT NULL)")
    }
}

const val DAILY_GOAL_XP = 30
fun today(): Long { val n = System.currentTimeMillis(); return (n + java.util.TimeZone.getDefault().getOffset(n)) / 86_400_000L }

object Db {
    @Volatile private var inst: AppDao? = null
    fun get(ctx: android.content.Context): AppDao = inst ?: synchronized(this) {
        inst ?: Room.databaseBuilder(ctx.applicationContext, AppDb::class.java, "nihongo.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().dao().also { inst = it }
    }
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = Db.get(app)
    val profiles = dao.profiles()
    val learned = dao.learned()
    val results = dao.results()
    val quizCount = dao.quizCount()
    val perfectCount = dao.perfectCount()
    val stats = kotlinx.coroutines.flow.MutableStateFlow(Stats.load(app))
    val sessions = dao.sessions()
    fun saveSession(scenario: String, score: Int, report: String) = viewModelScope.launch { dao.addSession(AiSession(scenario = scenario, score = score, report = report, day = today())) }
    fun saveResult(name: String, score: Int, total: Int) = viewModelScope.launch { dao.addResult(QuizResult(quiz = name, score = score, total = total, day = today()))
        Stats.record(getApplication<Application>(), quizzes = 1, correct = score)
        stats.value = Stats.load(getApplication<Application>())
    }

    fun onboard(nativeLang: String, level: String, goal: String) = viewModelScope.launch {
        dao.save(Profile(nativeLang = nativeLang, level = level, goal = goal))
        push()
    }
    fun setDark(v: Boolean) = viewModelScope.launch {
        dao.profiles().first().firstOrNull()?.let { dao.save(it.copy(dark = v)) }
    }
    fun markLearned(ch: String) = complete(ch, 10)
    fun addXp(n: Int) = complete("", n)
    fun complete(ch: String, gain: Int) = viewModelScope.launch {
        if (ch.isNotEmpty() && dao.learn(Learned(ch)) == -1L) return@launch
        val p = dao.profiles().first().firstOrNull() ?: return@launch
        val d = today()
        val streak = when { p.lastDay == d -> p.streak; p.lastDay == d - 1 -> p.streak + 1; else -> 1 }
        val base = if (p.lastDay == d) p.todayXp else 0
        dao.save(p.copy(xp = p.xp + gain, streak = streak, lastDay = d, todayXp = base + gain))
        record(ch, gain)
        push()
    }

    // ---- accounts and cloud sync
    val user = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    val syncing = kotlinx.coroutines.flow.MutableStateFlow(false)
    val syncMsg = kotlinx.coroutines.flow.MutableStateFlow("")
    private var pulled = false

    init {
        Cloud.auth.addAuthStateListener { a -> user.value = a.currentUser?.let { u -> u.email ?: u.uid } }
        if (Cloud.uid != null) sync()
    }

    private fun msg(e: Exception) = e.message ?: "Something went wrong"
    private fun attempt(done: (String?) -> Unit, block: suspend () -> Unit) = viewModelScope.launch {
        done(try { block(); null } catch (e: Exception) { msg(e) })
    }
    fun signIn(email: String, pw: String, done: (String?) -> Unit) = attempt(done) { Cloud.signIn(email, pw); pulled = false; syncNow() }
    fun register(email: String, pw: String, done: (String?) -> Unit) = attempt(done) { Cloud.register(email, pw); pulled = false; syncNow() }
    fun resetPassword(email: String, done: (String?) -> Unit) = attempt(done) { Cloud.reset(email) }
    fun google(ctx: android.content.Context, done: (String?) -> Unit) = attempt(done) { Cloud.google(ctx); pulled = false; syncNow() }
    fun signOut() { Cloud.signOut(); pulled = false; syncMsg.value = "" }
    fun deleteAccount(done: (String?) -> Unit) = attempt(done) { Cloud.deleteAccount(); pulled = false; syncMsg.value = "" }
    fun sync() { viewModelScope.launch { syncNow() } }

    private suspend fun syncNow() {
        if (Cloud.uid == null) return
        syncing.value = true
        try { pullMerge(); push() } finally { syncing.value = false }
    }

    private suspend fun pullMerge() {
        val c = try { Cloud.pull().also { pulled = true } } catch (e: Exception) { syncMsg.value = "Offline: will sync later"; return }
        if (c == null) return
        (c["learned"] as? List<*>)?.filterIsInstance<String>()?.forEach { dao.learn(Learned(it)) }
        val cl = (c["lastDay"] as? Number)?.toLong() ?: 0L
        val cx = (c["xp"] as? Number)?.toInt() ?: 0
        val cs = (c["streak"] as? Number)?.toInt() ?: 0
        val ct = (c["todayXp"] as? Number)?.toInt() ?: 0
        val lp = dao.profiles().first().firstOrNull()
        val merged = if (lp == null) Profile(
            nativeLang = c["nativeLang"] as? String ?: "English", level = c["level"] as? String ?: "Complete beginner",
            goal = c["goal"] as? String ?: "Live and work in Japan", xp = cx, streak = cs, lastDay = cl, todayXp = ct)
        else lp.copy(
            xp = maxOf(lp.xp, cx), lastDay = maxOf(lp.lastDay, cl),
            streak = when { cl > lp.lastDay -> cs; cl == lp.lastDay -> maxOf(lp.streak, cs); else -> lp.streak },
            todayXp = when { cl > lp.lastDay -> ct; cl == lp.lastDay -> maxOf(lp.todayXp, ct); else -> lp.todayXp })
        dao.save(merged)
    }

    private suspend fun push() {
        if (Cloud.uid == null) return
        if (!pulled) pullMerge()
        if (!pulled) return
        val p = dao.profiles().first().firstOrNull() ?: return
        val map = mapOf<String, Any>(
            "nativeLang" to p.nativeLang, "level" to p.level, "goal" to p.goal, "xp" to p.xp, "streak" to p.streak,
            "lastDay" to p.lastDay, "todayXp" to p.todayXp, "learned" to dao.learnedOnce(), "updatedAt" to System.currentTimeMillis())
        try { Cloud.push(map); syncMsg.value = "Synced"; try { Cloud.pushBoard(nick(), p.xp) } catch (e2: Exception) { } } catch (e: Exception) { syncMsg.value = "Sync failed: ${msg(e)}" }
    }

    // ---- gamification
    val board = kotlinx.coroutines.flow.MutableStateFlow<List<Pair<String, Int>>>(emptyList())
    val boardMsg = kotlinx.coroutines.flow.MutableStateFlow("")
    private fun nick() = Cloud.auth.currentUser?.email?.substringBefore("@")?.take(3)?.plus("•••") ?: "learner"
    private fun record(ch: String, gain: Int) {
        val lesson = ch.startsWith("lesson:")
        Stats.record(getApplication<Application>(), items = if (ch.isNotEmpty() && !lesson) 1 else 0, lessons = if (lesson) 1 else 0, xp = gain)
        stats.value = Stats.load(getApplication<Application>())
    }
    fun claim(key: String, xp: Int) {
        Stats.claim(getApplication<Application>(), key)
        stats.value = Stats.load(getApplication<Application>())
        addXp(xp)
    }
    fun refreshBoard() = viewModelScope.launch {
        boardMsg.value = "Loading…"
        try { val b = Cloud.topBoard(); board.value = b; boardMsg.value = if (b.isEmpty()) "No entries yet." else "" }
        catch (e: Exception) { boardMsg.value = "Couldn't load: ${msg(e)}" }
    }
}
