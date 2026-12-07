package com.homefit.app.domain.content

/**
 * Соответствие встроенных упражнений (RU) упражнениям из открытой базы
 * free-exercise-db (yuhonas, public domain) с фотографиями техники.
 * Ключ — нормализованное русское имя, значение — английское имя в базе.
 */
object ExerciseTechniqueImages {

    fun enNameFor(ruName: String): String? =
        map[ExerciseDescriptions.normalize(ruName)]

    private val map: Map<String, String> = listOf(
        // Грудь
        "Отжимания классические" to "Pushups",
        "Отжимания с колен" to "Incline Push-Up",
        "Отжимания широким хватом" to "Push-Up Wide",
        "Отжимания алмазные" to "Push-Ups - Close Triceps Position",
        "Отжимания с ногами на возвышении" to "Push-Ups With Feet Elevated",
        "Обратные отжимания от стула" to "Bench Dips",
        "Отжимания лучника" to "Single-Arm Push-Up",
        "Отжимания на кулаках" to "Pushups",
        "Отжимания с паузой" to "Pushups",
        "Медленные негативные отжимания" to "Pushups",
        "Отжимания с упором рук на возвышении" to "Incline Push-Up",
        "Отжимания с резинкой" to "Pushups",
        "Индийские отжимания" to "Pushups",
        // Спина
        "Подтягивания" to "Wide-Grip Rear Pull-Up",
        "Австралийские подтягивания" to "Bodyweight Mid Row",
        "Тяга гантели в наклоне" to "Bent Over Two-Dumbbell Row",
        "Тяга резинки к поясу" to "Bent Over Two-Dumbbell Row",
        "Тяга резинки к лицу" to "Face Pull",
        "Супермен" to "Superman",
        "Подтягивания обратным хватом" to "Chin-Up",
        "Негативные подтягивания" to "Rocky Pull-Ups/Pulldowns",
        "Подтягивания с резинкой" to "Band Assisted Pull-Up",
        "Вис на турнике" to "Scapular Pull-Up",
        "Тяга гантели одной рукой с опорой" to "One-Arm Dumbbell Row",
        "Шраги с гантелями" to "Dumbbell Shrug",
        "Гудморнинг с резинкой" to "Band Good Morning",
        "Пуловер с гантелью лёжа" to "Bent-Arm Dumbbell Pullover",
        "Тяга резинки сверху вниз" to "Rocky Pull-Ups/Pulldowns",
        // Ноги
        "Приседания" to "Bodyweight Squat",
        "Приседания с выпрыгиванием" to "Freehand Jump Squat",
        "Выпады" to "Bodyweight Walking Lunge",
        "Болгарские выпады" to "Dumbbell Lunges",
        "Гоблет-присед с гантелью" to "Dumbbell Squat",
        "Румынская тяга с гантелями" to "Barbell Deadlift",
        "Ягодичный мост" to "Butt Lift (Bridge)",
        "Зашагивания на возвышение" to "Dumbbell Step Ups",
        "Подъёмы на носки" to "Standing Calf Raises",
        "Приседания сумо" to "Plie Dumbbell Squat",
        "Обратные выпады" to "Crossover Reverse Lunge",
        "Выпады с прыжком" to "Scissors Jump",
        "Ягодичный мост на одной ноге" to "Single Leg Glute Bridge",
        "Подъёмы на носки на одной ноге" to "Dumbbell Seated One-Leg Calf Raise",
        "Разведение ног с резинкой" to "Side Leg Raises",
        "Пистолетик с опорой" to "Kettlebell Pistol Squat",
        // Плечи
        "Жим гантелей стоя" to "Standing Dumbbell Press",
        "Махи гантелями в стороны" to "Side Lateral Raise",
        "Пике-отжимания" to "Handstand Push-Ups",
        "Отжимания в стойке у стены" to "Handstand Push-Ups",
        "Жим Арнольда" to "Arnold Dumbbell Press",
        "Подъёмы гантелей перед собой" to "Side Laterals to Front Raise",
        "Махи гантелями в наклоне" to "Reverse Flyes",
        "Тяга в планке с гантелью" to "Alternating Renegade Row",
        // Руки
        "Сгибания на бицепс с гантелями" to "Barbell Curl",
        "Молотковые сгибания" to "Alternate Hammer Curl",
        "Разгибания на трицепс с гантелью" to "Dumbbell One-Arm Triceps Extension",
        "Французский жим с гантелью" to "Decline Dumbbell Triceps Extension",
        "Концентрированные сгибания" to "Concentration Curls",
        "Сгибания с резинкой стоя" to "Close-Grip EZ-Bar Curl with Band",
        "Отжимания узким хватом" to "Push-Ups - Close Triceps Position",
        "Сгибания Зоттмана" to "Zottman Curl",
        "Сгибания на бицепс сидя" to "Seated Dumbbell Curl",
        "Сгибания на бицепс с задержкой" to "Barbell Curl",
        // Кор
        "Планка" to "Plank",
        "Боковая планка" to "Push Up to Side Plank",
        "Скручивания" to "Crunches",
        "Подъёмы ног лёжа" to "Flat Bench Lying Leg Raise",
        "Русские скручивания" to "Russian Twist",
        "Альпинист" to "Mountain Climbers",
        "Планка с касанием плеч" to "Plank",
        "Дровосек с гантелью" to "Standing Cable Wood Chop",
        "Подъёмы корпуса лёжа" to "Sit-Up",
        "Скручивания с касанием носков" to "Crunch - Hands Overhead",
        "Диагональные скручивания" to "Cross-Body Crunch",
        "Подъёмы коленей в висе" to "Bent-Knee Hip Raise",
        // Кардио
        "Скалолаз" to "Mountain Climbers",
        "Прыжки со скакалкой без скакалки" to "Rope Jumping",
        "Прыжки из стороны в сторону" to "Side Hop-Sprint",
        "Спринт на месте" to "Bench Sprint",
        "Прыжки на возвышение" to "Box Jump (Multiple Response)",
    ).associate { ExerciseDescriptions.normalize(it.first) to it.second }
}
