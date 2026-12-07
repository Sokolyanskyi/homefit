package com.homefit.app

import com.homefit.app.data.db.entities.ExerciseKind
import com.homefit.app.domain.progression.LoggedSet
import com.homefit.app.domain.stats.StatsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StatsCalculatorTest {

    @Test
    fun `volume counts reps times weight when weight present`() {
        val set = LoggedSet(reps = 10, weightKg = 5f)
        assertEquals(50.0, StatsCalculator.setVolume(set), 0.001)
    }

    @Test
    fun `volume is zero for bodyweight sets`() {
        val set = LoggedSet(reps = 15)
        assertEquals(0.0, StatsCalculator.setVolume(set), 0.001)
    }

    @Test
    fun `totalReps counts bodyweight reps too`() {
        val sets = listOf(LoggedSet(reps = 15), LoggedSet(reps = 10, weightKg = 5f), LoggedSet(seconds = 30))
        assertEquals(25, StatsCalculator.totalReps(sets))
    }

    @Test
    fun `totalSeconds sums time sets`() {
        val sets = listOf(LoggedSet(seconds = 40), LoggedSet(seconds = 30), LoggedSet(reps = 10))
        assertEquals(70, StatsCalculator.totalSeconds(sets))
    }

    @Test
    fun `estimated 1RM uses Epley formula`() {
        assertEquals(100f * (1f + 5f / 30f), StatsCalculator.estimated1RM(100f, 5), 0.01f)
        assertEquals(0f, StatsCalculator.estimated1RM(0f, 10), 0.001f)
    }

    @Test
    fun `best result for reps kind is max reps`() {
        val sets = listOf(LoggedSet(reps = 12), LoggedSet(reps = 20), LoggedSet(reps = 8))
        assertEquals(20f, StatsCalculator.bestResult(ExerciseKind.REPS, sets)!!, 0.001f)
    }

    @Test
    fun `best result for time kind is max seconds`() {
        val sets = listOf(LoggedSet(seconds = 40), LoggedSet(seconds = 65))
        assertEquals(65f, StatsCalculator.bestResult(ExerciseKind.TIME, sets)!!, 0.001f)
    }

    @Test
    fun `best result for weight kind is max estimated 1RM`() {
        val sets = listOf(
            LoggedSet(reps = 10, weightKg = 20f),   // 1ПМ ≈ 26.7
            LoggedSet(reps = 5, weightKg = 25f),    // 1ПМ ≈ 29.2
        )
        assertEquals(25f * (1f + 5f / 30f), StatsCalculator.bestResult(ExerciseKind.WEIGHT_REPS, sets)!!, 0.01f)
    }

    @Test
    fun `best result on empty list is null`() {
        assertNull(StatsCalculator.bestResult(ExerciseKind.REPS, emptyList()))
    }
}
