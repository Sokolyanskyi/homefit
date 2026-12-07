package com.homefit.app.domain.json

import com.homefit.app.data.db.entities.ExerciseKind
import com.homefit.app.domain.model.MuscleGroups

/**
 * Разбор текстовых спецификаций из импортируемого JSON
 * («6-10», «12», «10 на каждую ногу», «30-60 секунд») в целевые
 * параметры упражнения. Чистый Kotlin — покрыт юнит-тестами.
 */
object ExerciseSpecParser {

    data class Parsed(
        val isTime: Boolean,
        val min: Int,
        val max: Int,
    )

    /** Разбор строки повторений/времени. */
    fun parseReps(raw: String?): Parsed {
        if (raw.isNullOrBlank()) return Parsed(isTime = false, min = 8, max = 12)
        val s = raw.lowercase().replace(',', '.')
        val isTime = s.contains("сек") || s.contains("мин") || s.contains("час")
        val numbers = Regex("""\d+(?:\.\d+)?""").findAll(s)
            .mapNotNull { it.value.toDoubleOrNull() }
            .toList()
        if (numbers.isEmpty()) return Parsed(isTime = isTime, min = 8, max = 12)
        // «2-3 минуты» → секунды
        val inSeconds = if (s.contains("мин") && !s.contains("сек")) numbers.map { it * 60 } else numbers
        val lo = inSeconds.min().toInt().coerceAtLeast(1)
        val hi = inSeconds.max().toInt().coerceAtLeast(lo)
        return Parsed(isTime = isTime, min = lo, max = hi)
    }

    /** Тип логирования: по единицам времени и оборудованию в названии. */
    fun kindFor(name: String, parsed: Parsed): ExerciseKind = when {
        parsed.isTime -> ExerciseKind.TIME
        WEIGHT_HINTS.any { name.lowercase().contains(it) } -> ExerciseKind.WEIGHT_REPS
        else -> ExerciseKind.REPS
    }

    private val WEIGHT_HINTS = listOf(
        "штанг", "гантел", "гриф", "гир", "резинк", "блин", "гоблет",
    )

    // Порядок правил важен: более специфичные группы раньше.
    private val MUSCLE_RULES: List<Pair<Regex, String>> = listOf(
        Regex("планк|скручиван|пресс|жук|лодочк|велосипед|альпинист|дровосек") to MuscleGroups.CORE,
        Regex("бицепс|трицепс|французск|предплеч|кист|молотков|разгибан|из-за головы") to MuscleGroups.ARMS,
        Regex("дельт|через стороны|махи|пике|стойк|сидя|стоя|разведени[ея].*наклон") to MuscleGroups.SHOULDERS,
        Regex("присед|выпад|носок|румынск|ягодиц|зашагиван|стульчик|мост|гоблет|пистолетик") to MuscleGroups.LEGS,
        Regex("тяга|подтягиван|шраг|спин|супермен|гудморнинг|ласточк") to MuscleGroups.BACK,
        Regex("отжиман|грудь|лёжа|лежа|наклон|пуловер") to MuscleGroups.CHEST,
        Regex("берпи|бег|джампинг|скалолаз|прыж|скакалк|бокс|спринт") to MuscleGroups.CARDIO,
    )

    /** Группа мышц по названию упражнения (первое совпадение по ключевым словам). */
    fun muscleFromName(name: String): String? {
        val n = name.lowercase()
        MUSCLE_RULES.forEach { (pattern, group) ->
            if (pattern.containsMatchIn(n)) return group
        }
        return null
    }

    /** Группа мышц из фокуса дня («Грудь, Плечи, Трицепс»). */
    fun muscleFromFocus(focus: List<String>): String? {
        focus.forEach { f ->
            val g = when {
                // «Предплечья» содержит «плеч» — руки проверяем раньше плеч
                f.contains("бицепс", true) || f.contains("трицепс", true) ||
                    f.contains("предплеч", true) || f.contains("рук", true) -> MuscleGroups.ARMS
                f.contains("груд", true) -> MuscleGroups.CHEST
                f.contains("спин", true) || f.contains("широч", true) -> MuscleGroups.BACK
                f.contains("ног", true) || f.contains("ягодиц", true) -> MuscleGroups.LEGS
                f.contains("плеч", true) || f.contains("дельт", true) -> MuscleGroups.SHOULDERS
                f.contains("пресс", true) || f.contains("кор", true) || f.contains("живот", true) -> MuscleGroups.CORE
                f.contains("кардио", true) -> MuscleGroups.CARDIO
                else -> null
            }
            if (g != null) return g
        }
        return null
    }

    /** Определение группы: имя надёжнее фокуса дня; фокус — запасной вариант. */
    fun muscleFor(name: String, dayFocus: List<String>): String {
        muscleFromName(name)?.let { return it }
        muscleFromFocus(dayFocus)?.let { return it }
        return dayFocus.firstOrNull() ?: "Другое"
    }
}
