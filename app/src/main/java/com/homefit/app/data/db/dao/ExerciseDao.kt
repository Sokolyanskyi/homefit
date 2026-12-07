package com.homefit.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.homefit.app.data.db.entities.ExerciseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {

    @Query("SELECT * FROM exercises ORDER BY isCustom, name")
    fun observeAll(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises ORDER BY id")
    suspend fun getAll(): List<ExerciseEntity>

    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun getById(id: Long): ExerciseEntity?

    @Query("SELECT * FROM exercises WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<Long>): List<ExerciseEntity>

    @Query(
        "SELECT * FROM exercises WHERE name LIKE '%' || :query || '%' " +
            "OR muscleGroup LIKE '%' || :query || '%' ORDER BY name"
    )
    suspend fun search(query: String): List<ExerciseEntity>

    @Insert
    suspend fun insert(exercise: ExerciseEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(exercises: List<ExerciseEntity>)

    @Update
    suspend fun update(exercise: ExerciseEntity)

    @Query("DELETE FROM exercises WHERE id = :id AND isCustom = 1")
    suspend fun deleteCustom(id: Long)

    @Query("SELECT COUNT(*) FROM exercises")
    suspend fun count(): Int

    /** Починка регистра групп (была запись константами CHEST вместо chest). */
    @Query(
        "UPDATE exercises SET muscleGroup = lower(muscleGroup) " +
            "WHERE muscleGroup IN ('CHEST','BACK','LEGS','SHOULDERS','ARMS','CORE','CARDIO')"
    )
    suspend fun normalizeGroups()

    /** Переименование стандартного упражнения (перевод EN → RU). */
    @Query("UPDATE exercises SET name = :to WHERE name = :from AND isCustom = 0")
    suspend fun renameExercise(from: String, to: String)

    /** Удаление дубликата стандартного упражнения, если русский аналог уже есть. */
    @Query("DELETE FROM exercises WHERE name = :name AND isCustom = 0")
    suspend fun deleteSystemExercise(name: String)
}
