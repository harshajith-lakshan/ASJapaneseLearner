package com.nihongoforge.app

import android.content.Context

data class Word(val unit: String, val jp: String, val kana: String, val romaji: String, val en: String, val si: String)
data class Verb(val jp: String, val kana: String, val group: Int, val en: String, val si: String)
data class Manner(val title: String, val en: String, val si: String)
data class JftRaw(val section: String, val prompt: String, val correct: String, val wrong: List<String>, val why: String, val speak: String?)

private fun rows(text: String, n: Int): List<List<String>> =
    text.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.map { it.split("|") }.filter { it.size >= n }

fun parseWords(t: String) = rows(t, 6).map { Word(it[0], it[1], it[2], it[3], it[4], it[5]) }
fun parseVerbs(t: String) = rows(t, 5).map { Verb(it[0], it[1], it[2].toInt(), it[3], it[4]) }
fun parseManners(t: String) = rows(t, 3).map { Manner(it[0], it[1], it[2]) }
fun parseJft(t: String) = rows(t, 8).map {
    JftRaw(it[0], it[1].replace("\\n", "\n"), it[2], listOf(it[3], it[4], it[5]), it[6], it[7].ifBlank { null })
}

data class Ex(val jp: String, val romaji: String, val en: String, val si: String)
data class Drill(val prompt: String, val correct: String, val wrong: List<String>, val why: String)
data class Grammar(val id: Int, val title: String, val en: String, val si: String, val examples: List<Ex>, val drills: List<Drill>)
data class Adj(val jp: String, val kana: String, val type: String, val en: String, val si: String)

fun parseKanji(t: String) = rows(t, 7).map { Kanji(it[0], it[1], it[2], it[3], it[4], it[5].toInt(), it[6]) }
fun parseAdj(t: String) = rows(t, 5).map { Adj(it[0], it[1], it[2], it[3], it[4]) }

fun parseGrammar(t: String): List<Grammar> {
    val out = mutableListOf<Grammar>()
    t.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.forEach { line ->
        val f = line.split("|")
        when (f[0]) {
            "G" -> if (f.size >= 5) out.add(Grammar(f[1].toInt(), f[2], f[3], f[4], emptyList(), emptyList()))
            "E" -> if (f.size >= 5 && out.isNotEmpty()) { val g = out.last(); out[out.lastIndex] = g.copy(examples = g.examples + Ex(f[1], f[2], f[3], f[4])) }
            "Q" -> if (f.size >= 7 && out.isNotEmpty()) { val g = out.last(); out[out.lastIndex] = g.copy(drills = g.drills + Drill(f[1], f[2], listOf(f[3], f[4], f[5]), f[6])) }
        }
    }
    return out
}

/** Course content lives in text asset files so new units can be added without touching code. */
object Content {
    var words: List<Word> = emptyList()
    var verbs: List<Verb> = emptyList()
    var manners: List<Manner> = emptyList()
    var jft: List<JftRaw> = emptyList()
    var grammar: List<Grammar> = emptyList()
    var adjectives: List<Adj> = emptyList()
    var course: List<CourseLesson> = emptyList()
    var kanji: List<Kanji> = emptyList()
    var particles: List<Grammar> = emptyList()
    val units: List<String> get() = words.map { it.unit }.distinct()

    fun load(ctx: Context) {
        if (words.isNotEmpty()) return
        fun read(n: String) = ctx.assets.open(n).bufferedReader().use { it.readText() }
        words = parseWords(read("vocab.txt"))
        verbs = parseVerbs(read("verbs.txt"))
        manners = parseManners(read("manners.txt"))
        jft = parseJft(read("jft.txt"))
        grammar = parseGrammar(read("grammar.txt"))
        adjectives = parseAdj(read("adjectives.txt"))
        course = parseCourse(read("course.txt"))
        kanji = parseKanji(read("kanji.txt"))
        particles = parseGrammar(read("particles.txt"))
    }
}
