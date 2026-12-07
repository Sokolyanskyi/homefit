package com.homefit.app.data.db.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.homefit.app.data.db.entities.WorkoutEntity
import com.homefit.app.data.db.entities.WorkoutSetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    @Query("SELECT * FROM workouts WHERE endedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    suspend fun getActiveWorkout(): WorkoutEntity?

    @Query("SELECT * FROM workouts WHERE endedAt IS NOT NULL ORDER BY startedAt DESC")
    fun observeCompleted(): Flow<List<WorkoutEntity>>

    @Query("SELECT * FROM workouts ORDER BY id")
    suspend fun getAllWorkouts(): List<WorkoutEntity>

    @Query("SELECT * FROM workout_sets ORDER BY id")
    suspend fun getAllSets(): List<WorkoutSetEntity>

    @Query("SELECT * FROM workouts WHERE id = :id")
    suspend fun getById(id: Long): WorkoutEntity?

    @Query("SELECT * FROM workout_sets WHERE workoutId = :workoutId ORDER BY exerciseId, position")
    suspend fun getSets(workoutId: Long): List<WorkoutSetEntity>

    @Query("SELECT * FROM workout_sets WHERE workoutId = :workoutId ORDER BY exerciseId, position")
    fun observeSets(workoutId: Long): Flow<List<WorkoutSetEntity>>

    @Insert
    suspend fun insertWorkout(workout: WorkoutEntity): Long

    @Insert
    suspend fun insertSet(set: WorkoutSetEntity): Long

    @Update
    suspend fun updateWorkout(workout: WorkoutEntity)

    @Update
    suspend fun updateSet(set: WorkoutSetEntity)

    @Query("DELETE FROM workout_sets WHERE id = :id")
    suspend fun deleteSet(id: Long)

    @Query("DELETE FROM workouts WHERE id = :id")
    suspend fun deleteWorkout(id: Long)

    /** Последние завершённые тренировки, в которых встречалось упражнение (от новых к старым). */
    @Query(
        "SELECT DISTINCT workouts.* FROM workouts " +
            "INNER JOIN workout_sets ON workout_sets.workoutId = workouts.id " +
            "WHERE workout_sets.exerciseId = :exerciseId AND workouts.endedAt IS NOT NULL " +
            "ORDER BY workouts.startedAt DESC LIMIT :limit"
    )
    suspend fun recentWorkoutsWithExercise(exerciseId: Long, limit: Int): List<WorkoutEntity>

    /** Все выполненные подходы упражнения во всех завершённых тренировках (от новых к старым). */
    @Query(
        "SELECT workout_sets.* FROM workout_sets " +
            "INNER JOIN workouts ON workouts.id = workout_sets.workoutId " +
            "WHERE workout_sets.exerciseId = :exerciseId " +
            "AND workout_sets.done = 1 AND workouts.endedAt IS NOT NULL " +
            "ORDER BY workouts.startedAt DESC"
    )
    suspend fun completedSetsForExercise(exerciseId: Long): List<WorkoutSetEntity>

    @Query(
        "SELECT * FROM workout_sets WHERE workoutId = :workoutId AND exerciseId = :exerciseId " +
            "AND done = 1 ORDER BY position"
    )
    suspend fun completedSetsForExerciseInWorkout(workoutId: Long, exerciseId: Long): List<WorkoutSetEntity>

    /** Все подходы упражнений за период — для недельной статистики. */
    @Query(
        "SELECT workout_sets.* FROM workout_sets " +
            "INNER JOIN workouts ON workouts.id = workout_sets.workoutId " +
            "WHERE workouts.endedAt IS NOT NULL AND workouts.startedAt >= :from"
    )
    suspend fun setsSince(from: Long): List<WorkoutSetEntity>

    /**
     * Подходы за период с группой мышц упражнения — для советов тренера
     * на главном экране (какие группы простаивают).
     */
    @Query(
        "SELECT workout_sets.*, exercises.muscleGroup AS muscleGroup, " +
            "workouts.startedAt AS workoutStartedAt FROM workout_sets " +
            "INNER JOIN workouts ON workouts.id = workout_sets.workoutId " +
            "INNER JOIN exercises ON exercises.id = workout_sets.exerciseId " +
            "WHERE workouts.endedAt IS NOT NULL AND workouts.startedAt >= :from"
    )
    suspend fun setsWithGroupSince(from: Long): List<SetWithGroup>

    /** Предыдущая завершённая тренировка с тем же названием — для сравнения объёма. */
    @Query(
        "SELECT * FROM workouts WHERE endedAt IS NOT NULL AND name = :name AND id != :excludeId " +
            "ORDER BY startedAt DESC LIMIT 1"
    )
    suspend fun previousCompletedByName(name: String, excludeId: Long): WorkoutEntity?

    /** Подходы упражнения с датой тренировки — для графика прогресса (от старых к новым). */
    @Query(
        "SELECT workout_sets.*, workouts.startedAt AS workoutStartedAt FROM workout_sets " +
            "INNER JOIN workouts ON workouts.id = workout_sets.workoutId " +
            "WHERE workout_sets.exerciseId = :exerciseId " +
            "AND workout_sets.done = 1 AND workouts.endedAt IS NOT NULL " +
            "ORDER BY workouts.startedAt"
    )
    suspend fun completedSetsWithDate(exerciseId: Long): List<SetWithDate>

    /** Упражнения, которые хотя бы раз выполнялись в завершённых тренировках. */
    @Query(
        "SELECT DISTINCT workout_sets.exerciseId FROM workout_sets " +
            "INNER JOIN workouts ON workouts.id = workout_sets.workoutId " +
            "WHERE workout_sets.done = 1 AND workouts.endedAt IS NOT NULL"
    )
    suspend fun exerciseIdsWithHistory(): List<Long>
}

data class SetWithDate(
    @Embedded val set: WorkoutSetEntity,
    val workoutStartedAt: Long,
)

/** Подход вместе с группой мышц упражнения — для советов по балансу недели. */
data class SetWithGroup(
    @Embedded val set: WorkoutSetEntity,
    val muscleGroup: String,
    val workoutStartedAt: Long,
)
