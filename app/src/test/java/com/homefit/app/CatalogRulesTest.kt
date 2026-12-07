package com.homefit.app

import com.homefit.app.data.db.entities.ExerciseKind
import com.homefit.app.domain.catalog.CatalogFilter
import com.homefit.app.domain.catalog.CatalogRules
import com.homefit.app.domain.catalog.CatalogSort
import com.homefit.app.domain.catalog.CatalogWorkout
import com.homefit.app.domain.catalog.ExerciseBlock
import com.homefit.app.domain.catalog.WorkoutCategory
import com.homefit.app.domain.catalog.WorkoutLevel
import com.homefit.app.domain.model.MuscleGroups
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogRulesTest {

    private fun workout(
        id: Long,
        name: String,
        minutes: Int,
        category: WorkoutCategory = WorkoutCategory.STRENGTH,
        level: WorkoutLevel = WorkoutLevel.ANY,
        dayCount: Int = 1,
        equipmentFree: Boolean = true,
        quiet: Boolean = true,
    ) = CatalogWorkout(
        id = id,
        name = name,
        note = "",
        dayCount = dayCount,
        category = category,
        level = level,
        minutes = minutes,
        kcal = CatalogRules.estimateKcal(minutes),
        equipmentFree = equipmentFree,
        quiet = quiet,
        searchText = "$name ${category.label} ${level.label}".lowercase(),
    )

    @Test
    fun `заявленное в названии время важнее расчёта`() {
        val blocks = listOf(listOf(ExerciseBlock(3, 15, 0, 60, timed = false)))
        assertEquals(10, CatalogRules.estimateMinutes("Пресс за 10 минут", blocks))
    }

    @Test
    fun `длительность по времени считается по подходам`() {
        // 3 подхода × (40 с работы + 20 с отдыха) = 180 с, плюс 90 с разминки → 4.5 мин → 5
        val blocks = listOf(listOf(ExerciseBlock(3, 0, 40, 20, timed = true)))
        assertEquals(5, CatalogRules.estimateMinutes("Планка", blocks))
    }

    @Test
    fun `длительность по повторениям не использует targetSeconds`() {
        // 3 × (12 повторов × 3 с + 30 с отдыха) = 198 с + 90 = 288 с → 5 мин
        val blocks = listOf(listOf(ExerciseBlock(3, 12, 40, 30, timed = false)))
        assertEquals(5, CatalogRules.estimateMinutes("Приседания", blocks))
    }

    @Test
    fun `пустая программа не даёт нулевую длительность по названию`() {
        assertEquals(0, CatalogRules.estimateMinutes("Пустая", emptyList()))
        assertEquals(7, CatalogRules.estimateMinutes("Круг 7 минут", emptyList()))
    }

    @Test
    fun `калории округляются до десятков`() {
        assertEquals(80, CatalogRules.estimateKcal(10))
        assertEquals(380, CatalogRules.estimateKcal(47))
    }

    @Test
    fun `калории зависят от категории`() {
        assertEquals(100, CatalogRules.estimateKcal(10, WorkoutCategory.CARDIO))
        assertEquals(50, CatalogRules.estimateKcal(10, WorkoutCategory.YOGA))
        assertEquals(40, CatalogRules.estimateKcal(10, WorkoutCategory.STRETCH))
    }

    @Test
    fun `тихая тренировка без прыжков`() {
        assertTrue(CatalogRules.isQuiet(listOf("Планка", "Скручивания")))
        assertFalse(CatalogRules.isQuiet(listOf("Планка", "Берпи")))
        assertFalse(CatalogRules.isQuiet(listOf("Приседания с выпрыгиванием")))
    }

    @Test
    fun `инвентарь определяется по упражнениям с весом`() {
        assertTrue(CatalogRules.isEquipmentFree(listOf(ExerciseKind.REPS, ExerciseKind.TIME)))
        assertFalse(CatalogRules.isEquipmentFree(listOf(ExerciseKind.REPS, ExerciseKind.WEIGHT_REPS)))
    }

    @Test
    fun `категория по названию перекрывает состав`() {
        val groups = mapOf(MuscleGroups.CARDIO to 10)
        assertEquals(
            WorkoutCategory.YOGA,
            CatalogRules.inferCategory("Йога для спины", groups),
        )
        assertEquals(
            WorkoutCategory.STRETCH,
            CatalogRules.inferCategory("Растяжка перед сном", groups),
        )
    }

    @Test
    fun `категория по составу`() {
        val cardio = mapOf(MuscleGroups.CARDIO to 8, MuscleGroups.LEGS to 2)
        val strength = mapOf(MuscleGroups.CHEST to 6, MuscleGroups.BACK to 4)
        assertEquals(WorkoutCategory.CARDIO, CatalogRules.inferCategory("Круг", cardio))
        assertEquals(WorkoutCategory.STRENGTH, CatalogRules.inferCategory("Круг", strength))
    }

    @Test
    fun `уровень по объёму`() {
        assertEquals(WorkoutLevel.ADVANCED, CatalogRules.inferLevel(4, 40))
        assertEquals(WorkoutLevel.ADVANCED, CatalogRules.inferLevel(1, 70))
        assertEquals(WorkoutLevel.MEDIUM, CatalogRules.inferLevel(2, 40))
        assertEquals(WorkoutLevel.BEGINNER, CatalogRules.inferLevel(1, 15))
        assertEquals(WorkoutLevel.ANY, CatalogRules.inferLevel(0, 0))
    }

    @Test
    fun `фильтр по категории и тексту`() {
        val all = listOf(
            workout(1, "Взрывная сила", 30, WorkoutCategory.STRENGTH),
            workout(2, "Кардио дома", 15, WorkoutCategory.CARDIO),
            workout(3, "Йога для спины", 20, WorkoutCategory.YOGA),
        )
        assertEquals(1, CatalogRules.filter(all, category = WorkoutCategory.CARDIO).size)
        assertEquals(1, CatalogRules.filter(all, query = "сила").size)
        assertEquals(listOf(2L), CatalogRules.filter(all, query = "кардио").map { it.id })
    }

    @Test
    fun `быстрые фильтры складываются по и`() {
        val all = listOf(
            workout(1, "Короткая", 10, level = WorkoutLevel.BEGINNER),
            workout(2, "Длинная", 40, level = WorkoutLevel.BEGINNER),
            workout(3, "С гантелями", 10, equipmentFree = false),
        )
        assertEquals(
            listOf(1L, 3L),
            CatalogRules.filter(all, filters = setOf(CatalogFilter.SHORT, CatalogFilter.BEGINNER))
                .map { it.id },
        )
        assertEquals(
            listOf(2L, 1L, 3L),
            CatalogRules.filter(all, filters = setOf(CatalogFilter.BEGINNER)).map { it.id },
        )
        assertEquals(
            listOf(2L, 1L),
            CatalogRules.filter(all, filters = setOf(CatalogFilter.NO_EQUIPMENT)).map { it.id },
        )
    }

    @Test
    fun `избранное фильтруется и поднимается вверх`() {
        val all = listOf(
            workout(1, "Альфа", 20),
            workout(2, "Бета", 20),
        )
        val favorites = setOf(2L)
        assertEquals(listOf(2L, 1L), CatalogRules.filter(all, favoriteIds = favorites).map { it.id })
        assertEquals(
            listOf(2L),
            CatalogRules.filter(all, favoritesOnly = true, favoriteIds = favorites).map { it.id },
        )
    }

    @Test
    fun `последняя открытая программа поднимается первой`() {
        val all = listOf(
            workout(1, "Альфа", 20, dayCount = 3),
            workout(2, "Бета", 20, dayCount = 5),
        )
        assertEquals(listOf(2L, 1L), CatalogRules.filter(all, lastProgramId = 2L).map { it.id })
        assertEquals(listOf(1L, 2L), CatalogRules.filter(all, lastProgramId = 1L).map { it.id })
    }

    @Test
    fun `сортировки`() {
        val all = listOf(
            workout(1, "Средняя", 25),
            workout(2, "Короткая", 8),
            workout(3, "Длинная", 45),
        )
        assertEquals(
            listOf(2L, 1L, 3L),
            CatalogRules.filter(all, sort = CatalogSort.SHORTEST).map { it.id },
        )
        assertEquals(
            listOf(3L, 2L, 1L),
            CatalogRules.filter(all, sort = CatalogSort.ALPHABET).map { it.id },
        )
    }
}
