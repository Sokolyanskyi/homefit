package com.homefit.app.data.repo

import com.homefit.app.data.db.dao.ExerciseDao
import com.homefit.app.data.db.entities.ExerciseEntity
import com.homefit.app.data.db.entities.ExerciseKind
import kotlinx.coroutines.flow.Flow

class ExerciseRepository(private val dao: ExerciseDao) {

    fun observeAll(): Flow<List<ExerciseEntity>> = dao.observeAll()

    suspend fun getById(id: Long): ExerciseEntity? = dao.getById(id)

    suspend fun getByIds(ids: List<Long>): List<ExerciseEntity> =
        if (ids.isEmpty()) emptyList() else dao.getByIds(ids)

    suspend fun search(query: String): List<ExerciseEntity> = dao.search(query)

    suspend fun addCustom(name: String, muscleGroup: String, kind: ExerciseKind): Long =
        dao.insert(
            ExerciseEntity(name = name.trim(), muscleGroup = muscleGroup, kind = kind, isCustom = true)
        )

    suspend fun update(exercise: ExerciseEntity) = dao.update(exercise)

    suspend fun deleteCustom(id: Long) = dao.deleteCustom(id)
}
