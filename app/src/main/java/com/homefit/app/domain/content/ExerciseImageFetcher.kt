package com.homefit.app.domain.content

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Подбор фотографии техники через открытую базу free-exercise-db
 * (yuhonas, public domain): индекс упражнений грузится один раз, дальше фото
 * ищутся мгновенно по маппингу RU→EN.
 *
 * Индекс кэшируется в `filesDir`: раньше кэш жил только в памяти и 2 МБ JSON
 * качались на каждом холодном старте. Сеть нужна только при первом запуске
 * (и раз в месяц на обновление).
 * Офлайн/ошибка → null, UI показывает заглушку.
 */
object ExerciseImageFetcher {

    private const val INDEX_URL =
        "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/dist/exercises.json"
    private const val IMAGE_BASE =
        "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/exercises/"
    private const val CACHE_NAME = "exercise_index.json"

    /** Индекс старше этого срока перекачивается (библиотека меняется редко). */
    private const val CACHE_TTL_MS = 30L * 24 * 60 * 60 * 1000

    private var indexCache: Map<String, String>? = null
    private val lookupCache = mutableMapOf<String, String?>()

    @Volatile private var cacheFile: File? = null

    /** Вызывается один раз из Application: включает дисковый кэш индекса. */
    fun attach(context: Context) {
        cacheFile = File(context.filesDir, CACHE_NAME)
    }

    suspend fun fetchImageUrl(exerciseName: String): String? = withContext(Dispatchers.IO) {
        val key = ExerciseDescriptions.normalize(exerciseName)
        synchronized(lookupCache) { if (lookupCache.containsKey(key)) return@withContext lookupCache[key] }
        val url = try {
            withTimeout(12_000) { resolve(exerciseName) }
        } catch (e: TimeoutCancellationException) {
            null
        } catch (e: Exception) {
            null
        }
        synchronized(lookupCache) { lookupCache[key] = url }
        url
    }

    private suspend fun resolve(exerciseName: String): String? {
        // Упражнения расширенной библиотеки: URL картинки уже в ассете.
        ExerciseContent.imageUrlFor(exerciseName)?.let { return it }
        val index = indexCache ?: loadIndex()?.also { indexCache = it } ?: return null
        val enName = ExerciseTechniqueImages.enNameFor(exerciseName) ?: return null
        return index[enName.lowercase()]
    }

    private fun loadIndex(): Map<String, String>? {
        val cached = readCached()
        if (cached != null) return cached

        val connection = URL(INDEX_URL).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            if (connection.responseCode != 200) return null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val index = parse(body)
            writeCached(body)
            index
        } catch (e: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    private fun readCached(): Map<String, String>? {
        val file = cacheFile ?: return null
        return try {
            if (!file.exists()) return null
            val age = System.currentTimeMillis() - file.lastModified()
            if (age > CACHE_TTL_MS) return null
            parse(file.readText(Charsets.UTF_8))
        } catch (e: Exception) {
            null
        }
    }

    private fun writeCached(body: String) {
        val file = cacheFile ?: return
        try {
            file.writeText(body, Charsets.UTF_8)
        } catch (e: Exception) {
            // Кэш — оптимизация: не записался, значит следующий старт сходит в сеть.
        }
    }

    private fun parse(body: String): Map<String, String> {
        val arr = JSONArray(body)
        return buildMap {
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                val image = item.optJSONArray("images")?.optString(0)
                if (!image.isNullOrBlank()) {
                    put(item.getString("name").lowercase(), IMAGE_BASE + image)
                }
            }
        }
    }
}
