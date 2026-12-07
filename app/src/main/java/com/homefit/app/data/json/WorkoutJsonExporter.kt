package com.homefit.app.data.json

import com.homefit.app.data.db.entities.ExerciseKind
import com.homefit.app.data.repo.ExerciseRepository
import com.homefit.app.data.repo.WorkoutRepository
import com.homefit.app.util.Formatters
import org.json.JSONArray
import org.json.JSONObject

/**
 * Сохранение прошедшей тренировки в JSON того же формата, что читает
 * [ProgramJsonImporter]: { "title": ..., "schedule": [ { "day", "focus",
 * "exercises": [ { "name", "sets", "reps" } ] } ] }.
 *
 * Тренировка сворачивается в один день: упражнения — по факту подходов,
 * повторения — диапазоном от минимума до максимума в подходе. Файл
 * импортируется обратно обычным импортом программы.
 */
object WorkoutJsonExporter {

    suspend fun build(
        workoutId: Long,
        workoutRepo: WorkoutRepository,
        exerciseRepo: ExerciseRepository,
    ): String {
        val workout = workoutRepo.getById(workoutId)
            ?: throw IllegalArgumentException("Тренировка не найдена")
        val sets = workoutRepo.getSets(workoutId)
        if (sets.isEmpty()) throw IllegalArgumentException("В тренировке нет записанных подходов")

        val exercises = exerciseRepo.getByIds(sets.map { it.exerciseId }.distinct())
            .associateBy { it.id }

        // Порядок — как в самой тренировке: первое появление упражнения.
        val order = mutableListOf<Long>()
        sets.forEach { if (it.exerciseId !in order) order += it.exerciseId }

        val date = Formatters.dateShort(Formatters.toLocalDate(workout.startedAt))
        val root = JSONObject()
        root.put("title", "${workout.name} · $date")

        val dayObj = JSONObject()
        dayObj.put("day", workout.name)
        val focus = order.mapNotNull { exercises[it]?.muscleGroup }
            .distinct()
            .map { com.homefit.app.domain.model.MuscleGroups.label(it) }
        if (focus.isNotEmpty()) dayObj.put("focus", JSONArray(focus))

        val rows = JSONArray()
        order.forEach { id ->
            val exercise = exercises[id] ?: return@forEach
            val own = sets.filter { it.exerciseId == id }.sortedBy { it.position }
            val row = JSONObject()
            row.put("name", exercise.name)
            row.put("sets", own.size)

            when (exercise.kind) {
                ExerciseKind.TIME -> {
                    val secs = own.mapNotNull { it.seconds }.filter { it > 0 }
                    row.put("reps", "${secs.maxOrNull() ?: 0} секунд")
                }
                ExerciseKind.WEIGHT_REPS, ExerciseKind.REPS -> {
                    val reps = own.mapNotNull { it.reps }.filter { it > 0 }
                    if (reps.isEmpty()) {
                        row.put("reps", "10")
                    } else {
                        val min = reps.min()
                        val max = reps.max()
                        row.put("reps", if (min == max) "$min" else "$min-$max")
                    }
                    // Вес — дополнительное поле поверх формата импорта:
                    // импорт его пропускает, человеку в файле он нужен.
                    if (exercise.kind == ExerciseKind.WEIGHT_REPS) {
                        val topWeight = own.mapNotNull { it.weight }.maxOrNull() ?: 0f
                        if (topWeight > 0f) row.put("weight", topWeight.toDouble())
                    }
                }
            }
            rows.put(row)
        }
        dayObj.put("exercises", rows)
        root.put("schedule", JSONArray().put(dayObj))
        return root.toString(2)
    }
}
