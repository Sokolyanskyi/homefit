package com.homefit.app.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * v1 → v2: таблица принятой прогрессии и уникальность имён упражнений.
 *
 * Миграция написана так, чтобы её можно было прогнать на живой базе с историей:
 * сначала дубли упражнений сливаются (ссылки из программ и подходов
 * переносятся на «оставшегося»), только потом ставится уникальный индекс.
 * Если дублей нет — блок слияния просто ничего не делает.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `progression_state` (" +
                "`exerciseId` INTEGER NOT NULL, " +
                "`repsMin` INTEGER NOT NULL, " +
                "`repsMax` INTEGER NOT NULL, " +
                "`seconds` INTEGER NOT NULL, " +
                "`weightKg` REAL, " +
                "`updatedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`exerciseId`), " +
                "FOREIGN KEY(`exerciseId`) REFERENCES `exercises`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_progression_state_exerciseId` " +
                "ON `progression_state` (`exerciseId`)"
        )

        mergeDuplicateExercises(db)

        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_exercises_name` ON `exercises` (`name`)")
    }
}

/**
 * v3 → v4: записи веса тела для вкладки «Вес».
 *
 * Таблица самостоятельная (без внешних ключей): вес живёт своей жизнью,
 * отдельно от тренировок. Индекс по времени — график и история читают
 * записи всегда в порядке recordedAt.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `weight_entries` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`weightKg` REAL NOT NULL, " +
                "`recordedAt` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_weight_entries_recordedAt` " +
                "ON `weight_entries` (`recordedAt`)"
        )
    }
}

/**
 * v2 → v3: метаданные каталога у программ (категория и уровень).
 *
 * Обе колонки добавляются со значением по умолчанию '' — существующие
 * программы пользователя не перезаписываются, каталог просто угадывает
 * категорию по содержимому, пока её не задали вручную.
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `programs` ADD COLUMN `category` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `programs` ADD COLUMN `level` TEXT NOT NULL DEFAULT ''")
    }
}

/**
 * Оставляет по одному упражнению на каждое имя. Ссылки из `program_exercises`
 * и `workout_sets` переносятся на самое раннее упражнение с этим именем —
 * история и программы продолжают работать, просто без задвоенных карточек.
 */
private fun mergeDuplicateExercises(db: SupportSQLiteDatabase) {
    val duplicates = mutableListOf<Pair<String, Long>>()
    db.query("SELECT name, MIN(id) FROM exercises GROUP BY name HAVING COUNT(*) > 1").use { cursor ->
        while (cursor.moveToNext()) {
            duplicates += cursor.getString(0) to cursor.getLong(1)
        }
    }
    duplicates.forEach { (name, keeperId) ->
        val others = mutableListOf<Long>()
        db.query(
            "SELECT id FROM exercises WHERE name = ? AND id != ?",
            arrayOf<Any?>(name, keeperId),
        ).use { cursor ->
            while (cursor.moveToNext()) others += cursor.getLong(0)
        }
        if (others.isEmpty()) return@forEach

        val placeholders = others.joinToString(",") { "?" }
        val args = others.map { it as Any? }.toTypedArray()
        val argsWithKeeper = (listOf<Any?>(keeperId) + others).toTypedArray()
        db.execSQL(
            "UPDATE program_exercises SET exerciseId = ? WHERE exerciseId IN ($placeholders)",
            argsWithKeeper,
        )
        db.execSQL(
            "UPDATE workout_sets SET exerciseId = ? WHERE exerciseId IN ($placeholders)",
            argsWithKeeper,
        )
        db.execSQL("DELETE FROM exercises WHERE id IN ($placeholders)", args)
    }
}
