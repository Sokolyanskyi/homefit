package com.homefit.app.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.homefit.app.data.db.entities.WeightEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WeightDao {

    /** Все записи по возрастанию времени — для графика и истории. */
    @Query("SELECT * FROM weight_entries ORDER BY recordedAt ASC, id ASC")
    fun observeAll(): Flow<List<WeightEntryEntity>>

    /** Разовый снимок всех записей — для экспорта бэкапа. */
    @Query("SELECT * FROM weight_entries ORDER BY recordedAt ASC, id ASC")
    suspend fun getAll(): List<WeightEntryEntity>

    @Query("SELECT * FROM weight_entries ORDER BY recordedAt DESC, id DESC LIMIT 1")
    suspend fun latest(): WeightEntryEntity?

    @Insert
    suspend fun insert(entry: WeightEntryEntity): Long

    @Update
    suspend fun update(entry: WeightEntryEntity)

    @Delete
    suspend fun delete(entry: WeightEntryEntity)
}
