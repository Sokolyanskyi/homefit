package com.homefit.app.data.json

import com.homefit.app.data.db.entities.ExerciseKind
import com.homefit.app.data.repo.ExerciseRepository
import com.homefit.app.data.repo.ProgramRepository
import org.json.JSONArray
import org.json.JSONObject

/**
 * Экспорт программы в JSON того же формата, что понимает импорт:
 * { "title": ..., "schedule": [ { "day", "focus"?, "exercises": [...] } ] }.
 */
object ProgramJsonExporter {

    suspend fun build(
        programId: Long,
        programRepo: ProgramRepository,
        exerciseRepo: ExerciseRepository,
    ): String {
        val withDays = programRepo.getWithDays(programId)
            ?: throw IllegalArgumentException("Программа не найдена")

        val root = JSONObject()
        root.put("title", withDays.program.name)
        if (withDays.program.note.isNotBlank()) root.put("note", withDays.program.note)

        val schedule = JSONArray()
        withDays.days
            .sortedBy { it.day.position }
            .forEach { dayWithRows ->
                val dayObj = JSONObject()
                dayObj.put("day", dayWithRows.day.name)
                if (dayWithRows.exercises.isEmpty()) {
                    dayObj.put("focus", JSONArray().put("Отдых"))
                    dayObj.put("exercises", JSONArray())
                } else {
                    val exercises = JSONArray()
                    dayWithRows.exercises
                        .sortedBy { it.position }
                        .forEach { row ->
                            val exercise = exerciseRepo.getById(row.exerciseId) ?: return@forEach
                            val exObj = JSONObject()
                            exObj.put("name", exercise.name)
                            exObj.put("sets", row.targetSets)
                            exObj.put(
                                "reps",
                                when {
                                    exercise.kind == ExerciseKind.TIME ->
                                        if (row.targetSeconds > 0) "${row.targetSeconds} секунд" else "40 секунд"
                                    row.targetRepsMin == row.targetRepsMax -> "${row.targetRepsMin}"
                                    else -> "${row.targetRepsMin}-${row.targetRepsMax}"
                                },
                            )
                            exercises.put(exObj)
                        }
                    dayObj.put("exercises", exercises)
                }
                schedule.put(dayObj)
            }

        root.put("schedule", schedule)
        return root.toString(2)
    }
}
