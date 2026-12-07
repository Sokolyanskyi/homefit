package com.homefit.app.data.repo

import com.homefit.app.data.db.dao.ProgramDao
import com.homefit.app.data.db.dao.ProgramWithDays
import com.homefit.app.data.db.entities.ProgramDayEntity
import com.homefit.app.data.db.entities.ProgramEntity
import com.homefit.app.data.db.entities.ProgramExerciseEntity
import kotlinx.coroutines.flow.Flow

class ProgramRepository(private val dao: ProgramDao) {

    fun observeAll(): Flow<List<ProgramEntity>> = dao.observeAll()

    fun observeWithDays(id: Long): Flow<ProgramWithDays?> = dao.observeWithDays(id)

    suspend fun getWithDays(id: Long): ProgramWithDays? = dao.getWithDays(id)

    suspend fun getAllPrograms(): List<ProgramEntity> = dao.getAll()

    suspend fun getDays(programId: Long): List<ProgramDayEntity> = dao.getDays(programId)

    suspend fun getDayExercises(dayId: Long): List<ProgramExerciseEntity> = dao.getDayExercises(dayId)

    suspend fun dayCounts(): List<com.homefit.app.data.db.dao.DayCount> = dao.dayCounts()

    suspend fun getAllDays(): List<ProgramDayEntity> = dao.getAllDays()

    suspend fun getAllDayExercises(): List<ProgramExerciseEntity> = dao.getAllDayExercises()

    /** Категория и уровень — метаданные каталога, редактируются отдельно от имени. */
    suspend fun updateMeta(program: ProgramEntity, category: String, level: String) =
        dao.updateProgram(program.copy(category = category, level = level))

    suspend fun createProgram(name: String, note: String = ""): Long =
        dao.insertProgram(ProgramEntity(name = name.trim(), note = note.trim()))

    suspend fun updateProgram(program: ProgramEntity) = dao.updateProgram(program)

    suspend fun deleteProgram(id: Long) = dao.deleteProgram(id)

    suspend fun addDay(programId: Long, name: String): Long {
        val position = (dao.getDays(programId).maxOfOrNull { it.position } ?: -1) + 1
        return dao.insertDay(
            ProgramDayEntity(programId = programId, name = name.trim(), position = position)
        )
    }

    suspend fun deleteDay(dayId: Long) = dao.deleteDay(dayId)

    suspend fun updateDay(day: ProgramDayEntity) = dao.updateDay(day)

    suspend fun addExercise(
        dayId: Long,
        exerciseId: Long,
        targetSets: Int,
        targetRepsMin: Int,
        targetRepsMax: Int,
        targetSeconds: Int,
        restSeconds: Int,
    ) {
        val position = (dao.getDayExercises(dayId).maxOfOrNull { it.position } ?: -1) + 1
        dao.insertDayExercises(
            listOf(
                ProgramExerciseEntity(
                    dayId = dayId,
                    exerciseId = exerciseId,
                    position = position,
                    targetSets = targetSets,
                    targetRepsMin = targetRepsMin,
                    targetRepsMax = targetRepsMax,
                    targetSeconds = targetSeconds,
                    restSeconds = restSeconds,
                )
            )
        )
    }

    suspend fun updateDayExercise(row: ProgramExerciseEntity) = dao.updateDayExercises(listOf(row))

    /**
     * Новый порядок упражнений дня: список id сверху вниз становится
     * позицией 0..N. Пишется одним пакетом — после перетаскивания.
     */
    suspend fun reorderDayExercises(dayId: Long, orderedRowIds: List<Long>) {
        val rows = dao.getDayExercises(dayId).associateBy { it.id }
        val updates = orderedRowIds.mapIndexedNotNull { index, id ->
            rows[id]?.copy(position = index)
        }
        if (updates.isNotEmpty()) dao.updateDayExercises(updates)
    }

    suspend fun removeExerciseFromDay(rowId: Long) = dao.deleteDayExercise(rowId)
}
