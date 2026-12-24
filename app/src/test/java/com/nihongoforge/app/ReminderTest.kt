package com.nihongoforge.app
import org.junit.Assert.*
import org.junit.Test
class ReminderTest {
    private fun prof(streak: Int, last: Long, xp: Int) = Profile(nativeLang = "English", level = "N5", goal = "Study", streak = streak, lastDay = last, todayXp = xp)
    @Test fun goalReachedGivesNoReminder() = assertNull(reminderText(prof(3, 10, 30), 10))
    @Test fun streakWarning() = assertTrue(reminderText(prof(3, 9, 30), 10)!!.contains("3-day"))
    @Test fun partialProgress() = assertTrue(reminderText(prof(1, 10, 10), 10)!!.contains("20 XP"))
    @Test fun freshUser() = assertNotNull(reminderText(prof(0, 0, 0), 10))
}
