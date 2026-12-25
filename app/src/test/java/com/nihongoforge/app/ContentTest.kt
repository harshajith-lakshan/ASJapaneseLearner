package com.nihongoforge.app
import org.junit.Assert.*
import org.junit.Test
class ContentTest {
    @Test fun fourteenLessons() = assertEquals(14, lessons.size)
    @Test fun uniqueLessonIds() = assertEquals(lessons.size, lessons.map { it.id }.toSet().size)
    @Test fun twentyKanji() = assertEquals(20, kanjiList.size)
    @Test fun numberQuizHasFourOptions() = numberQuestions().forEach { assertEquals(4, it.options.size); assertTrue(it.answer in it.options) }
    @Test fun kanjiQuizValid() = kanjiQuestions(true).forEach { assertTrue(it.answer in it.options) }
}
