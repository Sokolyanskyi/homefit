package com.homefit.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.room.Room
import com.homefit.app.data.SettingsRepository
import com.homefit.app.data.db.AppDatabase
import com.homefit.app.data.db.MIGRATION_1_2
import com.homefit.app.data.db.MIGRATION_2_3
import com.homefit.app.data.db.MIGRATION_3_4
import com.homefit.app.data.repo.ExerciseRepository
import com.homefit.app.data.repo.ProgramRepository
import com.homefit.app.data.repo.ProgressionRepository
import com.homefit.app.data.repo.WeightRepository
import com.homefit.app.data.repo.WorkoutRepository
import com.homefit.app.notify.WeightReminder
import com.homefit.app.data.seed.SeedData
import com.homefit.app.domain.content.ExerciseContent
import com.homefit.app.domain.content.ExerciseImageFetcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class HomeFitApp : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database by lazy {
        Room.databaseBuilder(this, AppDatabase::class.java, AppDatabase.NAME)
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
            .build()
    }

    val exerciseRepository by lazy { ExerciseRepository(database.exerciseDao()) }
    val programRepository by lazy { ProgramRepository(database.programDao()) }
    val workoutRepository by lazy { WorkoutRepository(database.workoutDao()) }
    val progressionRepository by lazy { ProgressionRepository(database.progressionDao()) }
    val weightRepository by lazy { WeightRepository(database.weightDao()) }
    val settingsRepository by lazy { SettingsRepository(this) }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        applicationScope.launch {
            // Недельное напоминание «пора взвеситься»: будильник переставляется
            // при каждом старте процесса — это идемпотентно и покрывает и
            // перезагрузку телефона, и сдвиг времени.
            if (settingsRepository.weightRemindersEnabled.first()) {
                WeightReminder.scheduleNext(this@HomeFitApp)
            }
            // Разовая миграция темы на новый дефолт «Неон».
            settingsRepository.migrateThemeToNeon()
            // Расширенная библиотека (описания + картинки) — грузится один раз.
            ExerciseContent.attach(this@HomeFitApp)
            ExerciseImageFetcher.attach(this@HomeFitApp)
            val stored = settingsRepository.seedVersion.first()
            if (stored < SeedData.SEED_VERSION) {
                SeedData.seed(
                    database.exerciseDao(),
                    database.programDao(),
                    ExerciseContent.seedSpecs().map {
                        SeedData.ExerciseSpec(it.name, it.muscleGroup, it.kind)
                    },
                    ExerciseContent.renameSpecs().map { it.from to it.to },
                )
                settingsRepository.setSeedVersion(SeedData.SEED_VERSION)
            }
        }
    }

    private fun createNotificationChannels() {
        val channel = NotificationChannel(
            CHANNEL_REST,
            "Таймер отдыха",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Уведомление об окончании отдыха между подходами"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 350, 250, 350)
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)

        val weight = NotificationChannel(
            CHANNEL_WEIGHT,
            "Напоминания о весе",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Недельное напоминание записать вес тела"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 200, 150, 200)
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(weight)
    }

    companion object {
        const val CHANNEL_REST = "rest_timer"
        const val CHANNEL_WEIGHT = "weight_reminder"
    }
}
