package com.nihongoforge.app
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class ContentDataTest {
    private fun f(n: String) = File("src/main/assets/$n").readText()
    private fun count(t: String) = t.lines().map { it.trim() }.count { it.isNotEmpty() && !it.startsWith("#") }

    @Test fun vocabParsesFully() {
        val t = f("vocab.txt"); val w = parseWords(t)
        assertEquals(count(t), w.size); assertTrue(w.size >= 200)
        assertEquals(w.size, w.map { it.jp }.toSet().size)
        assertTrue(w.all { it.en.isNotBlank() && it.si.isNotBlank() && it.romaji.isNotBlank() })
    }
    @Test fun verbsValid() {
        val t = f("verbs.txt"); val v = parseVerbs(t)
        assertEquals(count(t), v.size); assertTrue(v.size >= 130); assertTrue(v.all { it.group in 1..3 })
        assertEquals(v.size, v.map { it.jp }.toSet().size)
        assertTrue(v.all { (0..3).map { k -> conj(it.jp, it.group, k) }.toSet().size == 4 })
    }
    @Test fun mannersParse() { val t = f("manners.txt"); assertEquals(count(t), parseManners(t).size) }
    @Test fun jftBankValid() {
        val t = f("jft.txt"); val q = parseJft(t)
        assertEquals(count(t), q.size); assertTrue(q.size >= 100)
        assertEquals(q.size, q.map { it.prompt }.toSet().size)
        listOf("vocab" to 7, "conv" to 6, "vform" to 30, "listen" to 14, "read" to 10).forEach { (sec, n) -> assertTrue(sec, q.count { it.section == sec } >= n) }
        q.forEach { assertEquals(3, it.wrong.size); assertFalse(it.correct in it.wrong); assertEquals(3, it.wrong.toSet().size) }
        assertTrue(q.filter { it.section == "listen" }.all { it.speak != null })
        assertTrue(q.all { it.section in listOf("vocab", "conv", "vform", "listen", "read") })
    }
    @Test fun conjugation() {
        assertEquals("食べます", conj("食べる", 2, 0)); assertEquals("飲んで", conj("飲む", 1, 2))
        assertEquals("書いて", conj("書く", 1, 2)); assertEquals("行って", conj("行く", 1, 2))
        assertEquals("話した", conj("話す", 1, 3)); assertEquals("買わない", conj("買う", 1, 1))
        assertEquals("来ない", conj("来る", 3, 1)); assertEquals("こない", conj("くる", 3, 1))
        assertEquals("した", conj("する", 3, 3)); assertEquals("勉強して", conj("勉強する", 3, 2))
        assertEquals("ない", conj("ある", 1, 1)); assertEquals("つくります", conj("つくる", 1, 0))
        assertEquals("泳いだ", conj("泳ぐ", 1, 3)); assertEquals("遊んで", conj("遊ぶ", 1, 2))
        assertEquals("待って", conj("待つ", 1, 2)); assertEquals("みた", conj("みる", 2, 3))
    }
}
