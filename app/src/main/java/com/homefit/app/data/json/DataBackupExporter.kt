package com.homefit.app.data.json

import com.homefit.app.HomeFitApp
import com.homefit.app.data.db.entities.ExerciseEntity
import com.homefit.app.data.db.entities.ProgramDayEntity
import com.homefit.app.data.db.entities.ProgramEntity
import com.homefit.app.data.db.entities.ProgramExerciseEntity
import com.homefit.app.data.db.entities.ProgressionStateEntity
import com.homefit.app.data.db.entities.WeightEntryEntity
import com.homefit.app.data.db.entities.WorkoutEntity
import com.homefit.app.data.db.entities.WorkoutSetEntity
import org.json.JSONArray
import org.json.JSONObject

/** Полный бэкап данных приложения: все таблицы БД плюс постоянные настройки. */
object DataBackupExporter {

    const val FORMAT_VERSION = 1

    suspend fun build(app: HomeFitApp): String {
        val db = app.database
        val root = JSONObject()
        root.put("format", "homefit-backup")
        root.put("formatVersion", FORMAT_VERSION)
        root.put("appVersion", "1.7.1")
        root.put("exportedAt", System.currentTimeMillis())
        root.put("settings", JSONObject(app.settingsRepository.exportSnapshot()))

        root.put("exercises", JSONArray().apply {
            db.exerciseDao().getAll().forEach { put(it.toJson()) }
        })
        root.put("programs", JSONArray().apply {
            app.programRepository.getAllPrograms().forEach { put(it.toJson()) }
        })
        root.put("programDays", JSONArray().apply {
            app.programRepository.getAllDays().forEach { put(it.toJson()) }
        })
        root.put("programExercises", JSONArray().apply {
            app.programRepository.getAllDayExercises().forEach { put(it.toJson()) }
        })
        root.put("workouts", JSONArray().apply {
            db.workoutDao().getAllWorkouts().forEach { put(it.toJson()) }
        })
        root.put("workoutSets", JSONArray().apply {
            db.workoutDao().getAllSets().forEach { put(it.toJson()) }
        })
        root.put("progression", JSONArray().apply {
            db.progressionDao().getAll().forEach { put(it.toJson()) }
        })
        root.put("weightEntries", JSONArray().apply {
            db.weightDao().getAll().forEach { put(it.toJson()) }
        })

        return root.toString(2)
    }

    /** Короткая сводка для диалога подтверждения. */
    suspend fun summary(app: HomeFitApp): String {
        val db = app.database
        val workouts = db.workoutDao().getAllWorkouts().size
        val sets = db.workoutDao().getAllSets().size
        val programs = app.programRepository.getAllPrograms().size
        val exercises = db.exerciseDao().getAll().size
        val weights = db.weightDao().getAll().size
        val weightPart = if (weights > 0) ", $weights записей веса" else ""
        return "$programs программ, $exercises упражнений, $workouts тренировок, $sets подходов$weightPart"
    }
}

/** org.json удаляет ключ при null — для бэкапа нужен явный JSON null. */
private fun JSONObject.putN(key: String, value: Any?) = put(key, value ?: JSONObject.NULL)

private fun ExerciseEntity.toJson() = JSONObject().apply {
    put("id", id); put("name", name); put("muscleGroup", muscleGroup)
    put("kind", kind.name); put("isCustom", isCustom); put("createdAt", createdAt)
}

private fun ProgramEntity.toJson() = JSONObject().apply {
    put("id", id); put("name", name); put("note", note); put("createdAt", createdAt)
    put("category", category); put("level", level)
}

private fun ProgramDayEntity.toJson() = JSONObject().apply {
    put("id", id); put("programId", programId); put("name", name); put("position", position)
}

private fun ProgramExerciseEntity.toJson() = JSONObject().apply {
    put("id", id); put("dayId", dayId); put("exerciseId", exerciseId); put("position", position)
    put("targetSets", targetSets); put("targetRepsMin", targetRepsMin)
    put("targetRepsMax", targetRepsMax); put("targetSeconds", targetSeconds)
    put("restSeconds", restSeconds)
}

private fun WorkoutEntity.toJson() = JSONObject().apply {
    put("id", id); put("startedAt", startedAt); putN("endedAt", endedAt)
    put("name", name); putN("programDayId", programDayId); put("note", note)
}

private fun WorkoutSetEntity.toJson() = JSONObject().apply {
    put("id", id); put("workoutId", workoutId); put("exerciseId", exerciseId)
    put("position", position); putN("reps", reps); putN("seconds", seconds)
    putN("weight", weight?.toDouble()); put("done", done)
}

private fun ProgressionStateEntity.toJson() = JSONObject().apply {
    put("exerciseId", exerciseId); put("repsMin", repsMin); put("repsMax", repsMax)
    put("seconds", seconds); putN("weightKg", weightKg?.toDouble()); put("updatedAt", updatedAt)
}

private fun WeightEntryEntity.toJson() = JSONObject().apply {
    put("id", id); put("weightKg", weightKg.toDouble()); put("recordedAt", recordedAt)
}
