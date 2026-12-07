package com.homefit.app.domain.content

import android.content.Context
import com.homefit.app.data.db.entities.ExerciseKind
import org.json.JSONArray
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Расширенная библиотека упражнений из открытой базы free-exercise-db
 * (yuhonas, public domain, ~800 позиций): русская библиотека остаётся
 * основной, сюда добавлены международные упражнения с английскими
 * названиями, техникой выполнения и фото (CDN jsDelivr).
 *
 * Данные лежат в ассете assets/exercises_extra.json и загружаются один
 * раз при старте приложения. Фото не грузятся заранее — только при
 * открытии карточки, как и раньше.
 */
object ExerciseContent {

    /** Спецификация для сида: имя, группа мышц, тип логирования. */
    data class SeedSpec(val name: String, val muscleGroup: String, val kind: ExerciseKind)

    /** Переименование в базе: старое EN-имя → русское. */
    data class RenameSpec(val from: String, val to: String)

    private val attached = AtomicBoolean(false)

    @Volatile private var descriptions: Map<String, String> = emptyMap()
    @Volatile private var images: Map<String, String> = emptyMap()
    @Volatile private var seeds: List<SeedSpec> = emptyList()
    @Volatile private var renames: List<RenameSpec> = emptyList()

    /** Загрузить ассет. Повторные вызовы игнорируются. */
    fun attach(context: Context) {
        if (!attached.compareAndSet(false, true)) return
        try {
            val json = context.assets.open("exercises_extra.json")
                .bufferedReader(Charsets.UTF_8).use { it.readText() }
            val arr = JSONArray(json)
            val desc = mutableMapOf<String, String>()
            val img = mutableMapOf<String, String>()
            val seedList = mutableListOf<SeedSpec>()
            val renamesList = mutableListOf<RenameSpec>()
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                val name = item.getString("n")
                val key = ExerciseDescriptions.normalize(name)
                val image = item.optString("i").takeIf { it.isNotBlank() && it != "null" }
                desc[key] = item.optString("d")
                image?.let { img[key] = it }
                seedList += SeedSpec(
                    name = name,
                    muscleGroup = item.getString("g"),
                    kind = ExerciseKind.valueOf(item.getString("k")),
                )
                val en = item.optString("en").takeIf { it.isNotBlank() && it != "null" && it != name }
                if (en != null) {
                    // Страховка: если строка в базе ещё со старым EN-именем (или
                    // ранним машинным переводом), описание и картинка всё равно найдутся.
                    desc[ExerciseDescriptions.normalize(en)] = item.optString("d")
                    image?.let { img[ExerciseDescriptions.normalize(en)] = it }
                    renamesList.add(RenameSpec(from = en, to = name))
                }
            }
            descriptions = desc
            images = img
            seeds = seedList
            renames = renamesList
        } catch (_: Exception) {
            // Ассет отсутствует/битый — библиотека просто без дополнений.
        }
    }

    fun descriptionFor(name: String): String? =
        descriptions[ExerciseDescriptions.normalize(name)]

    fun imageUrlFor(name: String): String? =
        images[ExerciseDescriptions.normalize(name)]

    fun seedSpecs(): List<SeedSpec> = seeds

    fun renameSpecs(): List<RenameSpec> = renames
}
