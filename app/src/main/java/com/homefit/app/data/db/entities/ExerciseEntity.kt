package com.homefit.app.data.db.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Тип логирования упражнения. */
enum class ExerciseKind {
    /** Только повторения (вес тела). */
    REPS,

    /** Упражнение по времени (планка, кардио). */
    TIME,

    /** Повторения с весом (гантели, резинки). Вес опционален. */
    WEIGHT_REPS,
}

@Entity(
    tableName = "exercises",
    // Имена уникальны: дедупликация держалась только на коде импорта и сида,
    // а два упражнения с одним именем уже были возможны и терялись при импорте.
    indices = [Index(value = ["name"], unique = true)],
)
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val muscleGroup: String,
    val kind: ExerciseKind,
    val isCustom: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)
