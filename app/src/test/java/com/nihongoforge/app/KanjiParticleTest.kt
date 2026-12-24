package com.nihongoforge.app
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class KanjiParticleTest {
    private fun f(n: String) = File("src/main/assets/$n").readText()
    private val re = Regex("^(.+?) \\((.+?)\\) (.+)$")

    @Test fun kanjiValid() {
        val k = parseKanji(f("kanji.txt"))
        assertTrue(k.size >= 300); assertEquals(k.size, k.map { it.ch }.toSet().size)
        k.forEach { assertEquals(it.ch, 1, it.ch.length); assertTrue(it.strokes in 1..30); assertTrue(it.ex, re.matches(it.ex)); assertTrue(it.si.isNotBlank()) }
    }
    @Test fun particlesValid() {
        val g = parseGrammar(f("particles.txt"))
        assertTrue(g.size >= 24); assertTrue(g.sumOf { it.drills.size } >= 70)
        g.forEach { x ->
            assertTrue(x.examples.size >= 3); assertTrue(x.drills.size >= 3)
            x.drills.forEach { d -> assertTrue(d.prompt.contains("___")); assertEquals(3, d.wrong.toSet().size); assertFalse(d.correct in d.wrong) }
        }
    }
    @Test fun spacedRepetition() {
        assertEquals(0, nextBox(3, 0)); assertEquals(4, nextBox(3, 1)); assertEquals(5, nextBox(3, 2)); assertEquals(6, nextBox(6, 2))
        assertEquals(100L, dueDay(100, 0)); assertEquals(104L, dueDay(100, 3)); assertEquals(132L, dueDay(100, 6))
    }
}
