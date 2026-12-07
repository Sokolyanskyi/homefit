package com.homefit.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.homefit.app.data.db.dao.ExerciseDao
import com.homefit.app.data.db.dao.ProgramDao
import com.homefit.app.data.db.dao.ProgressionDao
import com.homefit.app.data.db.dao.WeightDao
import com.homefit.app.data.db.dao.WorkoutDao
import com.homefit.app.data.db.entities.ExerciseEntity
import com.homefit.app.data.db.entities.ProgramDayEntity
import com.homefit.app.data.db.entities.ProgramEntity
import com.homefit.app.data.db.entities.ProgramExerciseEntity
import com.homefit.app.data.db.entities.ProgressionStateEntity
import com.homefit.app.data.db.entities.WeightEntryEntity
import com.homefit.app.data.db.entities.WorkoutEntity
import com.homefit.app.data.db.entities.WorkoutSetEntity

@Database(
    entities = [
        ExerciseEntity::class,
        ProgramEntity::class,
        ProgramDayEntity::class,
        ProgramExerciseEntity::class,
        WorkoutEntity::class,
        WorkoutSetEntity::class,
        ProgressionStateEntity::class,
        WeightEntryEntity::class,
    ],
    version = 4,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun programDao(): ProgramDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun progressionDao(): ProgressionDao
    abstract fun weightDao(): WeightDao

    companion object {
        const val NAME = "homefit.db"
    }
}
