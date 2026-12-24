package com.nihongoforge.app
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class GrammarTest {
    private fun f(n: String) = File("src/main/assets/$n").readText()

    @Test fun grammarParses() {
        val g = parseGrammar(f("grammar.txt"))
        assertTrue(g.size >= 15)
        assertEquals(g.size, g.map { it.id }.toSet().size)
        g.forEach { x ->
            assertTrue("examples ${x.id}", x.examples.size >= 3); assertTrue("drills ${x.id}", x.drills.size >= 2)
            assertTrue(x.si.isNotBlank() && x.en.isNotBlank())
            x.drills.forEach { d -> assertEquals(3, d.wrong.toSet().size); assertFalse(d.correct in d.wrong); assertTrue(d.prompt.contains("___")) }
        }
    }
    @Test fun adjectivesValid() {
        val a = parseAdj(f("adjectives.txt"))
        assertTrue(a.size >= 45); assertEquals(a.size, a.map { it.jp }.toSet().size)
        a.forEach { x ->
            assertTrue(x.type == "i" || x.type == "na")
            if (x.type == "i") assertTrue(x.jp.endsWith("い"))
            assertEquals(5, (0..4).map { adjForm(x.jp, x.type, it) }.toSet().size)
        }
    }
    @Test fun adjectiveForms() {
        assertEquals("高くないです", adjForm("高い", "i", 1)); assertEquals("よくないです", adjForm("いい", "i", 1))
        assertEquals("安くなかったです", adjForm("安い", "i", 3)); assertEquals("きれいな", adjForm("きれい", "na", 4))
        assertEquals("元気じゃありませんでした", adjForm("元気", "na", 3))
    }
}
