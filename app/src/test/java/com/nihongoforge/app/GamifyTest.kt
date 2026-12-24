package com.nihongoforge.app
import org.junit.Assert.*
import org.junit.Test
class GamifyTest {
    @Test fun threeUniqueChallenges() { val c = challengesFor(123); assertEquals(3, c.size); assertEquals(3, c.map { it.id }.toSet().size) }
    @Test fun challengesStableForSameDay() = assertEquals(challengesFor(77).map { it.id }, challengesFor(77).map { it.id })
    @Test fun levels() { assertEquals(1, levelOf(0)); assertEquals(3, levelOf(250)); assertEquals("Beginner", levelName(1)) }
    @Test fun achievementsUnlockByProgress() {
        val ctx = AchCtx(xp = 600, streak = 3, hira = 46, kata = 0, kanji = 0, nums = 0, lessons = 0, quizzes = 1, perfect = 0)
        val unlocked = achievements.filter { it.value(ctx) >= it.target }.map { it.title }
        assertTrue("Hiragana Master" in unlocked); assertTrue("500 XP" in unlocked); assertFalse("Katakana Master" in unlocked)
    }
}
