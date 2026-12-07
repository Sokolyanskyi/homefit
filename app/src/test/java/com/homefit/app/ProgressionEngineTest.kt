package com.homefit.app

import com.homefit.app.data.db.entities.ExerciseKind
import com.homefit.app.domain.progression.LoggedSet
import com.homefit.app.domain.progression.ProgressionEngine
import com.homefit.app.domain.progression.ProgressionInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ProgressionEngineTest {

    private val repsInput = ProgressionInput(ExerciseKind.REPS, targetSets = 3, targetRepsMin = 8, targetRepsMax = 12, targetSeconds = 0)
    private val timeInput = ProgressionInput(ExerciseKind.TIME, targetSets = 3, targetRepsMin = 0, targetRepsMax = 0, targetSeconds = 40)
    private val weightInput = ProgressionInput(ExerciseKind.WEIGHT_REPS, targetSets = 3, targetRepsMin = 8, targetRepsMax = 12, targetSeconds = 0)

    @Test
    fun `no last session returns null`() {
        assertNull(ProgressionEngine.suggest(repsInput, null))
        assertNull(ProgressionEngine.suggest(repsInput, emptyList()))
    }

    @Test
    fun `reps - all sets reached max - suggests two more reps`() {
        val session = listOf(LoggedSet(reps = 12), LoggedSet(reps = 12), LoggedSet(reps = 12))
        val s = ProgressionEngine.suggest(repsInput, session)!!
        assertEquals("Добавь повторения", s.headline)
        assertEquals(14, s.suggestedReps)
    }

    @Test
    fun `reps - one set below min - suggests lower target`() {
        val session = listOf(LoggedSet(reps = 12), LoggedSet(reps = 7), LoggedSet(reps = 8))
        val s = ProgressionEngine.suggest(repsInput, session)!!
        assertEquals("Снизь планку", s.headline)
        assertEquals(7, s.suggestedReps)
    }

    @Test
    fun `reps - within range - hold the pace`() {
        val session = listOf(LoggedSet(reps = 10), LoggedSet(reps = 9), LoggedSet(reps = 12))
        val s = ProgressionEngine.suggest(repsInput, session)!!
        assertEquals("Держи темп", s.headline)
        assertNull(s.suggestedReps)
        assertNotNull(s.detail)
    }

    @Test
    fun `weight reps - all sets at max with weight - suggests heavier weight`() {
        val session = listOf(
            LoggedSet(reps = 12, weightKg = 8f),
            LoggedSet(reps = 12, weightKg = 8f),
            LoggedSet(reps = 12, weightKg = 8f),
        )
        val s = ProgressionEngine.suggest(weightInput, session)!!
        assertEquals("Повышай вес", s.headline)
        assertEquals(10.5f, s.suggestedWeightKg!!, 0.001f)
        assertEquals(8, s.suggestedReps)
    }

    @Test
    fun `weight reps - max without weight - suggests adding weight`() {
        val session = listOf(LoggedSet(reps = 12), LoggedSet(reps = 13), LoggedSet(reps = 12))
        val s = ProgressionEngine.suggest(weightInput, session)!!
        assertEquals("Добавь вес", s.headline)
        assertEquals(2.5f, s.suggestedWeightKg!!, 0.001f)
    }

    @Test
    fun `time - all sets reached target - suggests plus ten seconds`() {
        val session = listOf(LoggedSet(seconds = 40), LoggedSet(seconds = 45))
        val s = ProgressionEngine.suggest(timeInput, session)!!
        assertEquals("Добавь время", s.headline)
        assertEquals(50, s.suggestedSeconds)
    }

    @Test
    fun `time - far below target - suggests half`() {
        val session = listOf(LoggedSet(seconds = 15), LoggedSet(seconds = 18))
        val s = ProgressionEngine.suggest(timeInput, session)!!
        assertEquals("Снизь планку", s.headline)
        assertEquals(20, s.suggestedSeconds)
    }
}
