package com.homefit.app.data.db.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Запись веса тела: одна за взвешивание, обычно — раз в неделю. */
@Entity(
    tableName = "weight_entries",
    indices = [Index("recordedAt")],
)
data class WeightEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** кг; точность до 0.1. */
    val weightKg: Float,
    /** Момент взвешивания (epoch millis). */
    val recordedAt: Long,
)
