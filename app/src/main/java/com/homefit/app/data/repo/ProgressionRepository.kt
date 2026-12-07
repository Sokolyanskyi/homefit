package com.homefit.app.data.repo

import com.homefit.app.data.db.dao.ProgressionDao
import com.homefit.app.data.db.entities.ProgressionStateEntity
import kotlinx.coroutines.flow.Flow

/** Принятые цели double progression — то, что пользователь подтвердил кнопкой «Принять». */
class ProgressionRepository(private val dao: ProgressionDao) {

    fun observeAll(): Flow<List<ProgressionStateEntity>> = dao.observeAll()

    suspend fun getAll(): List<ProgressionStateEntity> = dao.getAll()

    suspend fun get(exerciseId: Long): ProgressionStateEntity? = dao.get(exerciseId)

    suspend fun save(state: ProgressionStateEntity) = dao.upsert(state)

    suspend fun reset(exerciseId: Long) = dao.delete(exerciseId)
}
