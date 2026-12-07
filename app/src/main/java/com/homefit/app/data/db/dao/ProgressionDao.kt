package com.homefit.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.homefit.app.data.db.entities.ProgressionStateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgressionDao {

    @Query("SELECT * FROM progression_state")
    fun observeAll(): Flow<List<ProgressionStateEntity>>

    @Query("SELECT * FROM progression_state")
    suspend fun getAll(): List<ProgressionStateEntity>

    @Query("SELECT * FROM progression_state WHERE exerciseId = :exerciseId")
    suspend fun get(exerciseId: Long): ProgressionStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: ProgressionStateEntity)

    @Query("DELETE FROM progression_state WHERE exerciseId = :exerciseId")
    suspend fun delete(exerciseId: Long)

    @Query("DELETE FROM progression_state")
    suspend fun clear()
}
