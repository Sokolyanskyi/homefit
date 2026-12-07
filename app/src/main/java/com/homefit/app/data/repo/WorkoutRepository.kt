package com.homefit.app.data.repo

import com.homefit.app.data.db.dao.WorkoutDao
import com.homefit.app.data.db.entities.WorkoutEntity
import com.homefit.app.data.db.entities.WorkoutSetEntity
import kotlinx.coroutines.flow.Flow

class WorkoutRepository(private val dao: WorkoutDao) {

    fun observeCompleted(): Flow<List<WorkoutEntity>> = dao.observeCompleted()

    fun observeSets(workoutId: Long): Flow<List<WorkoutSetEntity>> = dao.observeSets(workoutId)

    suspend fun getById(id: Long): WorkoutEntity? = dao.getById(id)

    suspend fun getSets(workoutId: Long): List<WorkoutSetEntity> = dao.getSets(workoutId)

    suspend fun getActiveWorkout(): WorkoutEntity? = dao.getActiveWorkout()

    suspend fun startWorkout(name: String, programDayId: Long?): Long =
        dao.insertWorkout(
            WorkoutEntity(startedAt = System.currentTimeMillis(), name = name, programDayId = programDayId)
        )

    suspend fun addSet(set: WorkoutSetEntity): Long = dao.insertSet(set)

    suspend fun updateSet(set: WorkoutSetEntity) = dao.updateSet(set)

    suspend fun deleteSet(id: Long) = dao.deleteSet(id)

    suspend fun finishWorkout(workoutId: Long) {
        val workout = dao.getById(workoutId) ?: return
        dao.updateWorkout(workout.copy(endedAt = System.currentTimeMillis()))
    }

    suspend fun deleteWorkout(id: Long) = dao.deleteWorkout(id)

    suspend fun recentWorkoutsWithExercise(exerciseId: Long, limit: Int = 3): List<WorkoutEntity> =
        dao.recentWorkoutsWithExercise(exerciseId, limit)

    suspend fun completedSetsForExercise(exerciseId: Long): List<WorkoutSetEntity> =
        dao.completedSetsForExercise(exerciseId)

    suspend fun completedSetsForExerciseInWorkout(workoutId: Long, exerciseId: Long): List<WorkoutSetEntity> =
        dao.completedSetsForExerciseInWorkout(workoutId, exerciseId)

    suspend fun setsSince(from: Long): List<WorkoutSetEntity> = dao.setsSince(from)

    suspend fun setsWithGroupSince(from: Long): List<com.homefit.app.data.db.dao.SetWithGroup> =
        dao.setsWithGroupSince(from)

    suspend fun previousCompletedByName(name: String, excludeId: Long): WorkoutEntity? =
        dao.previousCompletedByName(name, excludeId)

    suspend fun completedSetsWithDate(exerciseId: Long): List<com.homefit.app.data.db.dao.SetWithDate> =
        dao.completedSetsWithDate(exerciseId)

    suspend fun exerciseIdsWithHistory(): List<Long> = dao.exerciseIdsWithHistory()
}
