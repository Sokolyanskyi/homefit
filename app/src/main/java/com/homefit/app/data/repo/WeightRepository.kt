package com.homefit.app.data.repo

import com.homefit.app.data.db.dao.WeightDao
import com.homefit.app.data.db.entities.WeightEntryEntity
import kotlinx.coroutines.flow.Flow

/** Тонкий репозиторий над WeightDao: записи веса тела. */
class WeightRepository(private val dao: WeightDao) {

    /** Все записи по возрастанию времени. */
    fun observeEntries(): Flow<List<WeightEntryEntity>> = dao.observeAll()

    suspend fun latest(): WeightEntryEntity? = dao.latest()

    /**
     * Добавить или обновить взвешивание за сегодня: повторная запись в тот же
     * день правит существующую (защита от дублей при повторном тапе).
     * Возвращает id записи.
     */
    suspend fun saveToday(weightKg: Float, now: Long = System.currentTimeMillis()): Long {
        val today = latest()
        return if (today != null && isSameDay(today.recordedAt, now)) {
            dao.update(today.copy(weightKg = weightKg, recordedAt = now))
            today.id
        } else {
            dao.insert(WeightEntryEntity(weightKg = weightKg, recordedAt = now))
        }
    }

    suspend fun delete(entry: WeightEntryEntity) = dao.delete(entry)

    private fun isSameDay(a: Long, b: Long): Boolean {
        val zone = java.time.ZoneId.systemDefault()
        return java.time.Instant.ofEpochMilli(a).atZone(zone).toLocalDate() ==
            java.time.Instant.ofEpochMilli(b).atZone(zone).toLocalDate()
    }
}
