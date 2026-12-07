package com.homefit.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.homefit.app.ui.theme.Themes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

/** Локальные настройки: тема, версия наполнения библиотеки и т.п. */
class SettingsRepository(private val context: Context) {

    companion object {
        /** Порог по умолчанию: клавиатура в поле подхода гаснет через 15 с. */
        const val KEYBOARD_HIDE_DEFAULT = 15

        /** Варианты из настроек; 0 — «не скрывать». */
        val KEYBOARD_HIDE_OPTIONS = listOf(0, 5, 10, 15, 20, 30)
    }

    private val keyTheme = stringPreferencesKey("theme_id")
    private val keySeedVersion = intPreferencesKey("seed_version")

    /** Оформление: «system» / «light» / «dark» — чтобы светлые темы были видны в тёмном режиме. */
    private val keyThemeMode = stringPreferencesKey("theme_mode")

    /** Закреплённые («избранные») программы — держатся вверху списка. */
    private val keyPinnedPrograms = stringSetPreferencesKey("pinned_program_ids")

    /** Старый одиночный ключ — только для миграции. */
    private val keyPinnedProgram = longPreferencesKey("pinned_program_id")

    /** Спрашивали ли про разрешение на точные будильники (один раз). */
    private val keyExactAlarmAsked = booleanPreferencesKey("exact_alarm_asked")

    /** Недельное напоминание записать вес (каждый понедельник утром). */
    private val keyWeightReminders = booleanPreferencesKey("weight_reminders_enabled")

    /** Сколько секунд клавиатура остаётся открытой в полях подхода; 0 — не скрывать. */
    private val keyKeyboardHideSeconds = intPreferencesKey("keyboard_hide_seconds")

    /** Последняя открытая программа — показывается вверху, если нет закреплённых. */
    private val keyLastProgram = longPreferencesKey("last_program_id")

    /** Состояние активной тренировки: дополнительные упражнения и дедлайн отдыха. */
    private val keySessionWorkoutId = longPreferencesKey("session_workout_id")
    private val keySessionExtras = stringPreferencesKey("session_extra_ids")
    private val keySessionRestEndsAt = longPreferencesKey("session_rest_ends_at")
    private val keySessionRestTotal = intPreferencesKey("session_rest_total")

    val themeId: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[keyTheme] ?: Themes.DEFAULT_ID
    }

    /**
     * Разовая миграция на тему «Неон»: какой бы ни была сохранённая тема,
     * один раз включается новый дефолт (пользователь может сменить её в
     * палитре). Флаг защиты от повторного срабатывания.
     */
    suspend fun migrateThemeToNeon() {
        val migrated = booleanPreferencesKey("theme_migrated_neon_v2")
        // Читаем до записи: DataStore.edit сериализует запись на диск, и делать
        // это на каждом холодном старте ради флага, который уже стоит, незачем.
        if (context.dataStore.data.first()[migrated] == true) return
        context.dataStore.edit { prefs ->
            if (prefs[migrated] == true) return@edit
            prefs[keyTheme] = Themes.DEFAULT_ID
            prefs[migrated] = true
        }
    }

    suspend fun setTheme(id: String) {
        context.dataStore.edit { prefs -> prefs[keyTheme] = id }
    }

    /** true — пользователя уже спрашивали про «Будильники и напоминания». */
    val exactAlarmAsked: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[keyExactAlarmAsked] == true
    }

    suspend fun setExactAlarmAsked() {
        context.dataStore.edit { prefs -> prefs[keyExactAlarmAsked] = true }
    }

    /** По умолчанию напоминания о весе включены. */
    val weightRemindersEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[keyWeightReminders] ?: true
    }

    suspend fun setWeightRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[keyWeightReminders] = enabled }
    }

    val themeMode: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[keyThemeMode] ?: "system"
    }

    /**
     * Автоскрытие клавиатуры на полях подхода: секунды до закрытия.
     * 0 — не скрывать. Допустимые значения — [KEYBOARD_HIDE_OPTIONS].
     */
    val keyboardHideSeconds: Flow<Int> = context.dataStore.data.map { prefs ->
        val stored = prefs[keyKeyboardHideSeconds]
        if (stored != null && stored in KEYBOARD_HIDE_OPTIONS) stored else KEYBOARD_HIDE_DEFAULT
    }

    suspend fun setKeyboardHideSeconds(seconds: Int) {
        val value = if (seconds in KEYBOARD_HIDE_OPTIONS) seconds else KEYBOARD_HIDE_DEFAULT
        context.dataStore.edit { prefs -> prefs[keyKeyboardHideSeconds] = value }
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { prefs -> prefs[keyThemeMode] = mode }
    }

    val seedVersion: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[keySeedVersion] ?: 0
    }

    suspend fun setSeedVersion(version: Int) {
        context.dataStore.edit { prefs -> prefs[keySeedVersion] = version }
    }

    val pinnedProgramIds: Flow<Set<Long>> = context.dataStore.data.map { prefs ->
        val set = prefs[keyPinnedPrograms]?.mapNotNull { it.toLongOrNull() }?.toSet()
        if (set != null) {
            set
        } else {
            // Миграция со старого одиночного закрепления.
            prefs[keyPinnedProgram]?.let { setOf(it) } ?: emptySet()
        }
    }

    suspend fun togglePinnedProgram(id: Long) {
        context.dataStore.edit { prefs ->
            val cur = prefs[keyPinnedPrograms]?.mapNotNull { it.toLongOrNull() }?.toMutableSet()
                ?: prefs[keyPinnedProgram]?.let { mutableSetOf(it) }
                ?: mutableSetOf()
            prefs.remove(keyPinnedProgram)
            if (!cur.remove(id)) cur.add(id)
            prefs[keyPinnedPrograms] = cur.map { it.toString() }.toSet()
        }
    }

    suspend fun removePinnedProgram(id: Long) {
        context.dataStore.edit { prefs ->
            prefs[keyPinnedPrograms] = (prefs[keyPinnedPrograms]
                ?: emptySet()) - id.toString()
        }
    }

    val lastProgramId: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[keyLastProgram]
    }

    suspend fun setLastProgram(id: Long?) {
        context.dataStore.edit { prefs ->
            if (id == null) prefs.remove(keyLastProgram) else prefs[keyLastProgram] = id
        }
    }

    val activeSession: Flow<StoredSessionState?> = context.dataStore.data.map { prefs ->
        val workoutId = prefs[keySessionWorkoutId] ?: return@map null
        StoredSessionState(
            workoutId = workoutId,
            extraExerciseIds = prefs[keySessionExtras].orEmpty()
                .split(',')
                .mapNotNull { it.toLongOrNull() },
            restEndsAt = prefs[keySessionRestEndsAt] ?: 0L,
            restTotal = prefs[keySessionRestTotal] ?: 0,
        )
    }

    suspend fun saveSessionState(
        workoutId: Long,
        extraExerciseIds: List<Long>,
        restEndsAt: Long = 0L,
        restTotal: Int = 0,
    ) {
        context.dataStore.edit { prefs ->
            prefs[keySessionWorkoutId] = workoutId
            prefs[keySessionExtras] = extraExerciseIds.joinToString(",")
            if (restEndsAt > 0L && restTotal > 0) {
                prefs[keySessionRestEndsAt] = restEndsAt
                prefs[keySessionRestTotal] = restTotal
            } else {
                prefs.remove(keySessionRestEndsAt)
                prefs.remove(keySessionRestTotal)
            }
        }
    }

    suspend fun clearSessionState() {
        context.dataStore.edit { prefs ->
            prefs.remove(keySessionWorkoutId)
            prefs.remove(keySessionExtras)
            prefs.remove(keySessionRestEndsAt)
            prefs.remove(keySessionRestTotal)
        }
    }

    /** Постоянные настройки для полного бэкапа; состояние сессии не экспортируем. */
    suspend fun exportSnapshot(): Map<String, String> {
        val p = context.dataStore.data.first()
        return mapOf(
            "themeId" to (p[keyTheme] ?: Themes.DEFAULT_ID),
            "themeMode" to (p[keyThemeMode] ?: "system"),
            "pinnedProgramIds" to p[keyPinnedPrograms].orEmpty().joinToString(","),
            "lastProgramId" to (p[keyLastProgram]?.toString().orEmpty()),
            "keyboardHideSeconds" to (p[keyKeyboardHideSeconds] ?: KEYBOARD_HIDE_DEFAULT).toString(),
        )
    }
}

data class StoredSessionState(
    val workoutId: Long,
    val extraExerciseIds: List<Long>,
    val restEndsAt: Long,
    val restTotal: Int,
)
