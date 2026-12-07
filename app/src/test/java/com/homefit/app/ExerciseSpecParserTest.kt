package com.homefit.app

import com.homefit.app.data.db.entities.ExerciseKind
import com.homefit.app.domain.json.ExerciseSpecParser
import com.homefit.app.domain.model.MuscleGroups
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseSpecParserTest {

    @Test
    fun `range reps`() {
        val p = ExerciseSpecParser.parseReps("6-10")
        assertFalse(p.isTime)
        assertEquals(6, p.min)
        assertEquals(10, p.max)
    }

    @Test
    fun `single value reps`() {
        val p = ExerciseSpecParser.parseReps("12")
        assertEquals(12, p.min)
        assertEquals(12, p.max)
    }

    @Test
    fun `reps with words`() {
        val p = ExerciseSpecParser.parseReps("10 на каждую ногу")
        assertFalse(p.isTime)
        assertEquals(10, p.min)
        assertEquals(10, p.max)
    }

    @Test
    fun `seconds range becomes time`() {
        val p = ExerciseSpecParser.parseReps("30-60 секунд")
        assertTrue(p.isTime)
        assertEquals(30, p.min)
        assertEquals(60, p.max)
    }

    @Test
    fun `minutes converted to seconds`() {
        val p = ExerciseSpecParser.parseReps("2-3 минуты")
        assertTrue(p.isTime)
        assertEquals(120, p.min)
        assertEquals(180, p.max)
    }

    @Test
    fun `blank falls back to defaults`() {
        val p = ExerciseSpecParser.parseReps(null)
        assertFalse(p.isTime)
        assertEquals(8, p.min)
        assertEquals(12, p.max)
    }

    @Test
    fun `non numeric text falls back to defaults`() {
        val p = ExerciseSpecParser.parseReps("до отказа")
        assertEquals(8, p.min)
        assertEquals(12, p.max)
    }

    @Test
    fun `kind - barbell name is weight`() {
        val parsed = ExerciseSpecParser.parseReps("6-10")
        assertEquals(ExerciseKind.WEIGHT_REPS, ExerciseSpecParser.kindFor("Жим штанги лёжа", parsed))
    }

    @Test
    fun `kind - time spec wins`() {
        val parsed = ExerciseSpecParser.parseReps("30-60 секунд")
        assertEquals(ExerciseKind.TIME, ExerciseSpecParser.kindFor("Удержание тяжёлых гантелей", parsed))
    }

    @Test
    fun `kind - bodyweight is reps`() {
        val parsed = ExerciseSpecParser.parseReps("15-20")
        assertEquals(ExerciseKind.REPS, ExerciseSpecParser.kindFor("Скручивания", parsed))
    }

    @Test
    fun `muscle from name - main cases`() {
        assertEquals(MuscleGroups.CHEST, ExerciseSpecParser.muscleFromName("Жим штанги лёжа"))
        assertEquals(MuscleGroups.BACK, ExerciseSpecParser.muscleFromName("Тяга штанги в наклоне"))
        assertEquals(MuscleGroups.LEGS, ExerciseSpecParser.muscleFromName("Румынская тяга"))
        assertEquals(MuscleGroups.ARMS, ExerciseSpecParser.muscleFromName("Французский жим EZ-грифом"))
        assertEquals(MuscleGroups.SHOULDERS, ExerciseSpecParser.muscleFromName("Жим гантелей сидя"))
        assertEquals(MuscleGroups.SHOULDERS, ExerciseSpecParser.muscleFromName("Разведение гантелей в наклоне"))
        assertEquals(MuscleGroups.CORE, ExerciseSpecParser.muscleFromName("Скручивания"))
        assertEquals(MuscleGroups.CORE, ExerciseSpecParser.muscleFromName("Планка"))
    }

    @Test
    fun `muscle from focus`() {
        assertEquals(MuscleGroups.CHEST, ExerciseSpecParser.muscleFromFocus(listOf("Грудь", "Плечи")))
        assertEquals(MuscleGroups.ARMS, ExerciseSpecParser.muscleFromFocus(listOf("Предплечья")))
        assertEquals(null, ExerciseSpecParser.muscleFromFocus(listOf("Восстановление")))
    }

    @Test
    fun `muscle for - name beats focus, focus is fallback`() {
        assertEquals(
            MuscleGroups.CHEST,
            ExerciseSpecParser.muscleFor("Жим штанги лёжа", listOf("Спина")),
        )
        assertEquals(
            MuscleGroups.CHEST,
            ExerciseSpecParser.muscleFor("Совсем неизвестное", listOf("Грудь", "Плечи")),
        )
        assertEquals("Другое", ExerciseSpecParser.muscleFor("Совсем неизвестное", emptyList()))
    }
}
