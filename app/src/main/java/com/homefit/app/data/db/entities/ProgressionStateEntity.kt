package com.homefit.app.data.db.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Принятая цель double progression — перекрывает план программы для упражнения.
 *
 * План (`ProgramExerciseEntity`) остаётся неизменным, потому что одна программа
 * может использоваться месяцами и её цели — это «шаблон». А принятая подсказка
 * («повышай вес», «добей 12 повторов») живёт здесь и растёт от тренировки к
 * тренировке. Ключ — упражнение, а не строка плана: подход одного и того же
 * движения в разных программах должен прогрессировать одинаково.
 */
@Entity(
    tableName = "progression_state",
    foreignKeys = [
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("exerciseId")],
)
data class ProgressionStateEntity(
    @PrimaryKey val exerciseId: Long,
    val repsMin: Int,
    val repsMax: Int,
    val seconds: Int,
    /** Рабочий вес, принятый пользователем; null — вес не задан. */
    val weightKg: Float? = null,
    val updatedAt: Long = System.currentTimeMillis(),
)
