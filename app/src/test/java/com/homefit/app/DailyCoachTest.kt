package com.homefit.app

import com.homefit.app.domain.coach.CoachEngine
import com.homefit.app.domain.coach.DailyCoach
import com.homefit.app.domain.coach.DailyCoachInput
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyCoachTest {

    private val today = LocalDate.of(2026, 11, 19) // четверг

    private fun input(
        daysAgo: Int? = 2,
        workoutsThisWeek: Int = 1,
        plannedTitle: String? = "Грудь и трицепс",
        plannedGroup: String? = "chest",
        setsByGroup: Map<String, Int> = mapOf("chest" to 6, "back" to 6, "legs" to 3, "core" to 3, "shoulders" to 3, "arms" to 3),
        groupsLastThreeDays: Set<String> = setOf("chest"),
    ) = DailyCoachInput(
        today = today,
        lastWorkoutDate = daysAgo?.let { today.minusDays(it.toLong()) },
        workoutsThisWeek = workoutsThisWeek,
        weeklyGoal = 4,
        plannedTitle = plannedTitle,
        plannedGroup = plannedGroup,
        setsByGroup = setsByGroup,
        groupsLastThreeDays = groupsLastThreeDays,
    )

    @Test
    fun `no history - single first step tip`() {
        val tips = DailyCoach.tips(input(daysAgo = null, workoutsThisWeek = 0, setsByGroup = emptyMap()))
        assertEquals(1, tips.size)
        assertEquals("Первый шаг", tips.first().title)
    }

    @Test
    fun `trained today - recovery comes first`() {
        val tips = DailyCoach.tips(input(daysAgo = 0))
        assertEquals("Сегодня уже тренировался", tips.first().title)
    }

    @Test
    fun `day after training with same focus - suggests switching`() {
        val tips = DailyCoach.tips(input(daysAgo = 1, plannedGroup = "chest"))
        assertEquals("Смени фокус", tips.first().title)
    }

    @Test
    fun `two days off - back to training with day count`() {
        val tips = DailyCoach.tips(input(daysAgo = 3))
        val first = tips.first()
        assertEquals("Пора на тренировку", first.title)
        assertTrue(first.detail.contains("3 дня"))
    }

    @Test
    fun `long pause - return softly`() {
        val tips = DailyCoach.tips(input(daysAgo = 12))
        assertEquals("Возвращайся мягко", tips.first().title)
    }

    @Test
    fun `one workout left to weekly goal`() {
        val tips = DailyCoach.tips(input(daysAgo = 2, workoutsThisWeek = 3))
        assertTrue(tips.any { it.title == "До цели недели — 1 тренировка" })
    }

    @Test
    fun `closed week - recovery advice`() {
        val tips = DailyCoach.tips(input(daysAgo = 2, workoutsThisWeek = 4))
        assertTrue(tips.any { it.title == "Цель недели закрыта" })
    }

    @Test
    fun `forgotten legs - flagged`() {
        val tips = DailyCoach.tips(
            input(setsByGroup = mapOf("chest" to 9, "back" to 6, "core" to 3)),
        )
        assertTrue(tips.any { it.title == "Ноги без нагрузки" })
    }

    @Test
    fun `skewed week - balance tip`() {
        val tips = DailyCoach.tips(
            input(
                setsByGroup = mapOf(
                    "chest" to 20, "back" to 3, "legs" to 3,
                    "shoulders" to 2, "core" to 1, "arms" to 1,
                ),
            ),
        )
        assertTrue(tips.any { it.title == "Перекос нагрузки" })
    }

    @Test
    fun `active workout - no start or recovery advice`() {
        val tips = DailyCoach.tips(input(daysAgo = 1, workoutsThisWeek = 3).copy(activeWorkout = true))
        assertTrue(tips.none { it.title in setOf("Пора на тренировку", "Сутки после тренировки", "Смени фокус") })
        assertTrue(tips.any { it.title.startsWith("До цели недели") })
    }

    @Test
    fun `never more than three tips`() {
        val tips = DailyCoach.tips(
            input(
                daysAgo = 1,
                workoutsThisWeek = 3,
                setsByGroup = mapOf("chest" to 20, "back" to 2),
            ),
        )
        assertTrue(tips.size <= DailyCoach.MAX_TIPS)
        assertEquals(tips.size, tips.distinctBy { it.title }.size)
    }

    @Test
    fun `summary - first volume comparison is a baseline`() {
        val tip = CoachEngine.summaryTip(volume = 1200.0, reps = 36, setsCount = 3, previousVolume = null)
        assertNotNull(tip)
        assertEquals("База записана", tip!!.title)
    }

    @Test
    fun `summary - growth is reported as percent`() {
        val tip = CoachEngine.summaryTip(volume = 1300.0, reps = 39, setsCount = 3, previousVolume = 1000.0)
        assertEquals("Объём +30% к прошлой", tip!!.title)
    }

    @Test
    fun `summary - drop is a rest hint`() {
        val tip = CoachEngine.summaryTip(volume = 800.0, reps = 30, setsCount = 3, previousVolume = 1000.0)
        assertEquals("Объём −20% к прошлой", tip!!.title)
    }

    @Test
    fun `summary - empty workout has no volume`() {
        val tip = CoachEngine.summaryTip(volume = 0.0, reps = 0, setsCount = 0, previousVolume = 1000.0)
        assertEquals("Без записанных подходов", tip!!.title)
    }

    @Test
    fun `summary - bodyweight volume falls back to reps`() {
        val tip = CoachEngine.summaryTip(volume = 0.0, reps = 60, setsCount = 3, previousVolume = null)
        assertEquals("Работа без веса", tip!!.title)
    }
}
