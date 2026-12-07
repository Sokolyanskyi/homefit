package com.homefit.app.domain.model

/** Группы мышц с человекочитаемыми подписями на русском. */
object MuscleGroups {
    const val CHEST = "chest"
    const val BACK = "back"
    const val LEGS = "legs"
    const val SHOULDERS = "shoulders"
    const val ARMS = "arms"
    const val CORE = "core"
    const val CARDIO = "cardio"

    val all = listOf(CHEST, BACK, LEGS, SHOULDERS, ARMS, CORE, CARDIO)

    fun label(id: String): String = when (id) {
        CHEST -> "Грудь"
        BACK -> "Спина"
        LEGS -> "Ноги"
        SHOULDERS -> "Плечи"
        ARMS -> "Руки"
        CORE -> "Кор"
        CARDIO -> "Кардио"
        else -> id
    }
}
