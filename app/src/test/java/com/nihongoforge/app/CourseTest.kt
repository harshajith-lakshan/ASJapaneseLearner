package com.nihongoforge.app
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class CourseTest {
    private val lessons = parseCourse(File("src/main/assets/course.txt").readText())

    @Test fun lessonsParse() {
        assertTrue(lessons.size >= 28)
        assertEquals(lessons.size, lessons.map { it.id }.toSet().size)
        lessons.forEach { l ->
            assertTrue("vocab ${l.id}", l.vocab.size >= 8); assertTrue("dialogue ${l.id}", l.dialogue.size >= 6)
            assertTrue("activities ${l.id}", l.acts.size >= 8)
            assertTrue(l.noteEn.isNotBlank() && l.noteSi.isNotBlank() && l.titleSi.isNotBlank())
            assertTrue(l.acts.any { it is Act.Speak } && l.acts.any { it is Act.Order } && l.acts.any { it is Act.Match })
        }
    }
    @Test fun activitiesAreValid() {
        lessons.flatMap { it.acts }.forEach { a ->
            when (a) {
                is Act.Choice -> { assertEquals(3, a.wrong.toSet().size); assertFalse(a.correct in a.wrong); if (a.kind == "listen") assertNotNull(a.speak) }
                is Act.Order -> assertTrue(a.tokens.size >= 2)
                is Act.Match -> { assertTrue(a.pairs.size >= 3); assertEquals(a.pairs.size, a.pairs.map { it.first }.toSet().size); assertEquals(a.pairs.size, a.pairs.map { it.second }.toSet().size) }
                is Act.Speak -> assertTrue(a.target.isNotBlank())
            }
        }
    }
}
