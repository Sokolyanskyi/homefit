package com.homefit.app.data.db.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import com.homefit.app.data.db.entities.ProgramDayEntity
import com.homefit.app.data.db.entities.ProgramEntity
import com.homefit.app.data.db.entities.ProgramExerciseEntity
import kotlinx.coroutines.flow.Flow

data class ProgramDayWithExercises(
    @Embedded val day: ProgramDayEntity,
    @Relation(parentColumn = "id", entityColumn = "dayId")
    val exercises: List<ProgramExerciseEntity>,
)

data class ProgramWithDays(
    @Embedded val program: ProgramEntity,
    @Relation(entity = ProgramDayEntity::class, parentColumn = "id", entityColumn = "programId")
    val days: List<ProgramDayWithExercises>,
)

@Dao
interface ProgramDao {

    @Query("SELECT * FROM programs ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ProgramEntity>>

    @Query("SELECT * FROM programs WHERE id = :id")
    suspend fun getById(id: Long): ProgramEntity?

    @Query("SELECT * FROM programs")
    suspend fun getAll(): List<ProgramEntity>

    @Transaction
    @Query("SELECT * FROM programs WHERE id = :id")
    suspend fun getWithDays(id: Long): ProgramWithDays?

    @Transaction
    @Query("SELECT * FROM programs WHERE id = :id")
    fun observeWithDays(id: Long): Flow<ProgramWithDays?>

    @Query("SELECT * FROM program_days WHERE programId = :programId ORDER BY position")
    suspend fun getDays(programId: Long): List<ProgramDayEntity>

    @Query("SELECT * FROM program_exercises WHERE dayId = :dayId ORDER BY position")
    suspend fun getDayExercises(dayId: Long): List<ProgramExerciseEntity>

    @Query("SELECT * FROM program_days ORDER BY position")
    suspend fun getAllDays(): List<ProgramDayEntity>

    @Query("SELECT * FROM program_exercises ORDER BY position")
    suspend fun getAllDayExercises(): List<ProgramExerciseEntity>

    @Insert
    suspend fun insertProgram(program: ProgramEntity): Long

    @Insert
    suspend fun insertDay(day: ProgramDayEntity): Long

    @Update
    suspend fun updateDay(day: ProgramDayEntity)

    @Insert
    suspend fun insertDayExercises(list: List<ProgramExerciseEntity>)

    @Update
    suspend fun updateProgram(program: ProgramEntity)

    @Update
    suspend fun updateDayExercises(list: List<ProgramExerciseEntity>)

    @Query("DELETE FROM program_exercises WHERE id = :id")
    suspend fun deleteDayExercise(id: Long)

    @Query("DELETE FROM program_exercises WHERE dayId = :dayId")
    suspend fun deleteDayExercises(dayId: Long)

    @Query("DELETE FROM program_days WHERE id = :dayId")
    suspend fun deleteDay(dayId: Long)

    @Query("DELETE FROM programs WHERE id = :id")
    suspend fun deleteProgram(id: Long)

    @Query("SELECT COUNT(*) FROM programs")
    suspend fun count(): Int

    @Query("SELECT programId, COUNT(*) AS cnt FROM program_days GROUP BY programId")
    suspend fun dayCounts(): List<DayCount>
}

data class DayCount(val programId: Long, val cnt: Int)
