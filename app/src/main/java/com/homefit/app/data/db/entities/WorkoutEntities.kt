package com.homefit.app.data.db.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "workouts")
data class WorkoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAt: Long,
    /** null, пока тренировка активна. */
    val endedAt: Long? = null,
    val name: String = "Тренировка",
    /** Ссылка на день программы, из которого стартовала тренировка. */
    val programDayId: Long? = null,
    val note: String = "",
)

@Entity(
    tableName = "workout_sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("workoutId"), Index("exerciseId")],
)
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutId: Long,
    val exerciseId: Long,
    /** Номер подхода в рамках упражнения (с нуля). */
    val position: Int,
    val reps: Int? = null,
    val seconds: Int? = null,
    /** кг; 0 = без веса. */
    val weight: Float? = null,
    val done: Boolean = true,
)
