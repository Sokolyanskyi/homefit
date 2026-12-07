package com.homefit.app.data.json

import com.homefit.app.data.db.entities.ExerciseKind
import com.homefit.app.data.repo.ExerciseRepository
import com.homefit.app.data.repo.ProgramRepository
import com.homefit.app.domain.json.ExerciseSpecParser
import org.json.JSONArray
import org.json.JSONObject

data class ImportResult(
    val programName: String,
    val daysCount: Int,
    val exercisesCount: Int,
    val newExercisesCount: Int,
    /** true — существующая программа с таким названием обновлена, false — создана. */
    val updated: Boolean = false,
)

/**
 * Импорт программы из JSON вида:
 * { "title": ..., "schedule": [ { "day": "Понедельник", "focus": [...],
 *   "exercises": [ { "name": ..., "sets": 4, "reps": "6-10" } ] } ] }
 * а также мультиформата { "programs": [ { ... } ] }.
 *
 * Повторный импорт программы с тем же названием ОБНОВЛЯЕТ её (дни заменяются),
 * а не создаёт дубликат. Упражнения сопоставляются с библиотекой по имени
 * (без учёта регистра и «ё»); новые — создаются с угаданной группой мышц
 * и типом логирования.
 */
object ProgramJsonImporter {

    suspend fun import(
        json: String,
        exerciseRepo: ExerciseRepository,
        programRepo: ProgramRepository,
    ): ImportResult {
        val root = JSONObject(json)
        val programsArray = root.optJSONArray("programs")
        if (programsArray != null && programsArray.length() > 0) {
            var days = 0
            var exercises = 0
            var newExercises = 0
            var updatedAny = false
            val names = mutableListOf<String>()
            for (i in 0 until programsArray.length()) {
                val result = importOne(programsArray.getJSONObject(i), exerciseRepo, programRepo)
                days += result.daysCount
                exercises += result.exercisesCount
                newExercises += result.newExercisesCount
                updatedAny = updatedAny || result.updated
                names += result.programName
            }
            return ImportResult(
                programName = names.joinToString(", "),
                daysCount = days,
                exercisesCount = exercises,
                newExercisesCount = newExercises,
                updated = updatedAny,
            )
        }
        return importOne(root, exerciseRepo, programRepo)
    }

    private suspend fun importOne(
        obj: JSONObject,
        exerciseRepo: ExerciseRepository,
        programRepo: ProgramRepository,
    ): ImportResult {
        val title = obj.optString("title").ifBlank { "Импортированная программа" }
        val schedule = obj.optJSONArray("schedule")
            ?: throw IllegalArgumentException("В файле нет расписания (schedule)")
        if (schedule.length() == 0) throw IllegalArgumentException("Расписание (schedule) пустое")

        val existing = exerciseRepo.search("").associateBy { normalize(it.name) }
        val createdThisImport = mutableSetOf<String>()
        var newCount = 0

        // Обновление: программа с таким названием уже есть — заменяем её содержимое
        val normalizedTitle = normalize(title)
        val sameProgram = programRepo.getAllPrograms()
            .firstOrNull { normalize(it.name) == normalizedTitle }
        val updated = sameProgram != null
        if (sameProgram != null) programRepo.deleteProgram(sameProgram.id)

        val programId = programRepo.createProgram(title)
        var daysCount = 0
        var totalExercises = 0

        for (i in 0 until schedule.length()) {
            val day = schedule.getJSONObject(i)
            val dayName = day.optString("day").ifBlank { "День ${i + 1}" }
            val focus = buildList {
                day.optJSONArray("focus")?.let { arr ->
                    for (j in 0 until arr.length()) add(arr.optString(j))
                }
            }
            val label = if (focus.isNotEmpty()) "$dayName · ${focus.joinToString(", ")}" else dayName
            val dayId = programRepo.addDay(programId, label)
            daysCount++

            val exercises = day.optJSONArray("exercises") ?: continue
            for (j in 0 until exercises.length()) {
                val ex = exercises.getJSONObject(j)
                val name = ex.optString("name").trim()
                if (name.isEmpty()) continue
                val parsed = ExerciseSpecParser.parseReps(ex.optString("reps"))
                val kind = ExerciseSpecParser.kindFor(name, parsed)
                val sets = ex.optInt("sets", 3).coerceIn(1, 15)
                val muscle = ExerciseSpecParser.muscleFor(name, focus)

                val key = normalize(name)
                val exerciseId = existing[key]?.id ?: run {
                    if (createdThisImport.contains(key)) {
                        exerciseRepo.search(name).firstOrNull { normalize(it.name) == key }?.id
                            ?: exerciseRepo.addCustom(name, muscle, kind).also { newCount++ }
                    } else {
                        createdThisImport += key
                        newCount++
                        exerciseRepo.addCustom(name, muscle, kind)
                    }
                }

                val isTime = kind == ExerciseKind.TIME
                programRepo.addExercise(
                    dayId = dayId,
                    exerciseId = exerciseId,
                    targetSets = sets,
                    targetRepsMin = if (isTime) 0 else parsed.min,
                    targetRepsMax = if (isTime) 0 else parsed.max,
                    targetSeconds = if (isTime) (parsed.min + parsed.max) / 2 else 40,
                    restSeconds = 60,
                )
                totalExercises++
            }
        }

        return ImportResult(title, daysCount, totalExercises, newCount, updated)
    }

    fun normalize(s: String): String = s.trim().lowercase().replace('ё', 'е')
}
