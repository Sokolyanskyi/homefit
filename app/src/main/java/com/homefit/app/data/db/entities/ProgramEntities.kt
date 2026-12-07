package com.homefit.app.data.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "programs")
data class ProgramEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    /** Категория каталога: strength / cardio / yoga / stretch. Пусто — угадываем по содержимому. */
    @ColumnInfo(defaultValue = "''")
    val category: String = "",
    /** Уровень: any / beginner / medium / advanced. Пусто — угадываем по объёму. */
    @ColumnInfo(defaultValue = "''")
    val level: String = "",
)

@Entity(
    tableName = "program_days",
    foreignKeys = [
        ForeignKey(
            entity = ProgramEntity::class,
            parentColumns = ["id"],
            childColumns = ["programId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("programId")],
)
data class ProgramDayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val programId: Long,
    val name: String,
    val position: Int,
)

@Entity(
    tableName = "program_exercises",
    foreignKeys = [
        ForeignKey(
            entity = ProgramDayEntity::class,
            parentColumns = ["id"],
            childColumns = ["dayId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("dayId"), Index("exerciseId")],
)
data class ProgramExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayId: Long,
    val exerciseId: Long,
    val position: Int,
    val targetSets: Int = 3,
    /** Диапазон повторений для double progression. */
    val targetRepsMin: Int = 8,
    val targetRepsMax: Int = 12,
    /** Для упражнений типа TIME. */
    val targetSeconds: Int = 40,
    val restSeconds: Int = 60,
)
