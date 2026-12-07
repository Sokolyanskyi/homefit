package com.homefit.app.data.seed

import com.homefit.app.data.db.dao.ExerciseDao
import com.homefit.app.data.db.dao.ProgramDao
import com.homefit.app.data.db.entities.ExerciseEntity
import com.homefit.app.data.db.entities.ExerciseKind
import com.homefit.app.data.db.entities.ProgramDayEntity
import com.homefit.app.data.db.entities.ProgramEntity
import com.homefit.app.data.db.entities.ProgramExerciseEntity
import com.homefit.app.domain.catalog.WorkoutCategory
import com.homefit.app.domain.catalog.WorkoutLevel
import com.homefit.app.domain.model.MuscleGroups

/**
 * Встроенная библиотека упражнений (100 позиций) и 9 стартовых программ.
 * Сид идемпотентный: вставляет только то, чего ещё нет в базе (по имени) —
 * безопасно запускать на существующей установке при повышении SEED_VERSION.
 */
object SeedData {

    /** Версия наполнения. Увеличивать при добавлении упражнений/программ. */
    const val SEED_VERSION = 8

    data class ExerciseSpec(
        val name: String,
        val muscleGroup: String,
        val kind: ExerciseKind,
    )

    data class ProgramExerciseSpec(
        val exerciseName: String,
        val targetSets: Int,
        val targetRepsMin: Int = 8,
        val targetRepsMax: Int = 12,
        val targetSeconds: Int = 40,
        val restSeconds: Int = 60,
    )

    data class DaySpec(
        val name: String,
        val exercises: List<ProgramExerciseSpec>,
    )

    data class ProgramSpec(
        val name: String,
        val note: String,
        val days: List<DaySpec>,
        /** Категория каталога; для старых программ без поля — «Сила». */
        val category: WorkoutCategory = WorkoutCategory.STRENGTH,
        val level: WorkoutLevel = WorkoutLevel.ANY,
    )

    val exercises: List<ExerciseSpec> = listOf(
        // ── Грудь (13) ──────────────────────────────────────────────
        ExerciseSpec("Отжимания классические", MuscleGroups.CHEST, ExerciseKind.REPS),
        ExerciseSpec("Отжимания с колен", MuscleGroups.CHEST, ExerciseKind.REPS),
        ExerciseSpec("Отжимания широким хватом", MuscleGroups.CHEST, ExerciseKind.REPS),
        ExerciseSpec("Отжимания алмазные", MuscleGroups.CHEST, ExerciseKind.REPS),
        ExerciseSpec("Отжимания с ногами на возвышении", MuscleGroups.CHEST, ExerciseKind.REPS),
        ExerciseSpec("Обратные отжимания от стула", MuscleGroups.CHEST, ExerciseKind.REPS),
        ExerciseSpec("Отжимания лучника", MuscleGroups.CHEST, ExerciseKind.REPS),
        ExerciseSpec("Отжимания на кулаках", MuscleGroups.CHEST, ExerciseKind.REPS),
        ExerciseSpec("Отжимания с паузой", MuscleGroups.CHEST, ExerciseKind.REPS),
        ExerciseSpec("Медленные негативные отжимания", MuscleGroups.CHEST, ExerciseKind.REPS),
        ExerciseSpec("Отжимания с упором рук на возвышении", MuscleGroups.CHEST, ExerciseKind.REPS),
        ExerciseSpec("Отжимания с резинкой", MuscleGroups.CHEST, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Индийские отжимания", MuscleGroups.CHEST, ExerciseKind.REPS),

        // ── Спина (17) ──────────────────────────────────────────────
        ExerciseSpec("Подтягивания", MuscleGroups.BACK, ExerciseKind.REPS),
        ExerciseSpec("Австралийские подтягивания", MuscleGroups.BACK, ExerciseKind.REPS),
        ExerciseSpec("Тяга гантели в наклоне", MuscleGroups.BACK, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Тяга резинки к поясу", MuscleGroups.BACK, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Тяга резинки к лицу", MuscleGroups.BACK, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Супермен", MuscleGroups.BACK, ExerciseKind.TIME),
        ExerciseSpec("Подтягивания обратным хватом", MuscleGroups.BACK, ExerciseKind.REPS),
        ExerciseSpec("Негативные подтягивания", MuscleGroups.BACK, ExerciseKind.REPS),
        ExerciseSpec("Подтягивания с резинкой", MuscleGroups.BACK, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Вис на турнике", MuscleGroups.BACK, ExerciseKind.TIME),
        ExerciseSpec("Тяга гантели одной рукой с опорой", MuscleGroups.BACK, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Шраги с гантелями", MuscleGroups.BACK, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Гудморнинг с резинкой", MuscleGroups.BACK, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Обратная планка", MuscleGroups.BACK, ExerciseKind.TIME),
        ExerciseSpec("Ласточка", MuscleGroups.BACK, ExerciseKind.TIME),
        ExerciseSpec("Пуловер с гантелью лёжа", MuscleGroups.BACK, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Тяга резинки сверху вниз", MuscleGroups.BACK, ExerciseKind.WEIGHT_REPS),

        // ── Ноги (18) ───────────────────────────────────────────────
        ExerciseSpec("Приседания", MuscleGroups.LEGS, ExerciseKind.REPS),
        ExerciseSpec("Приседания с выпрыгиванием", MuscleGroups.LEGS, ExerciseKind.REPS),
        ExerciseSpec("Выпады", MuscleGroups.LEGS, ExerciseKind.REPS),
        ExerciseSpec("Болгарские выпады", MuscleGroups.LEGS, ExerciseKind.REPS),
        ExerciseSpec("Гоблет-присед с гантелью", MuscleGroups.LEGS, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Румынская тяга с гантелями", MuscleGroups.LEGS, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Ягодичный мост", MuscleGroups.LEGS, ExerciseKind.REPS),
        ExerciseSpec("Зашагивания на возвышение", MuscleGroups.LEGS, ExerciseKind.REPS),
        ExerciseSpec("Подъёмы на носки", MuscleGroups.LEGS, ExerciseKind.REPS),
        ExerciseSpec("Приседания сумо", MuscleGroups.LEGS, ExerciseKind.REPS),
        ExerciseSpec("Боковые выпады", MuscleGroups.LEGS, ExerciseKind.REPS),
        ExerciseSpec("Обратные выпады", MuscleGroups.LEGS, ExerciseKind.REPS),
        ExerciseSpec("Выпады с прыжком", MuscleGroups.LEGS, ExerciseKind.REPS),
        ExerciseSpec("Ягодичный мост на одной ноге", MuscleGroups.LEGS, ExerciseKind.REPS),
        ExerciseSpec("Стульчик у стены", MuscleGroups.LEGS, ExerciseKind.TIME),
        ExerciseSpec("Подъёмы на носки на одной ноге", MuscleGroups.LEGS, ExerciseKind.REPS),
        ExerciseSpec("Разведение ног с резинкой", MuscleGroups.LEGS, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Пистолетик с опорой", MuscleGroups.LEGS, ExerciseKind.REPS),

        // ── Плечи (11) ──────────────────────────────────────────────
        ExerciseSpec("Жим гантелей стоя", MuscleGroups.SHOULDERS, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Махи гантелями в стороны", MuscleGroups.SHOULDERS, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Пике-отжимания", MuscleGroups.SHOULDERS, ExerciseKind.REPS),
        ExerciseSpec("Отжимания в стойке у стены", MuscleGroups.SHOULDERS, ExerciseKind.REPS),
        ExerciseSpec("Жим Арнольда", MuscleGroups.SHOULDERS, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Подъёмы гантелей перед собой", MuscleGroups.SHOULDERS, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Махи гантелями в наклоне", MuscleGroups.SHOULDERS, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Y-подъёмы лёжа", MuscleGroups.SHOULDERS, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Держак в стойке у стены", MuscleGroups.SHOULDERS, ExerciseKind.TIME),
        ExerciseSpec("Круги руками", MuscleGroups.SHOULDERS, ExerciseKind.TIME),
        ExerciseSpec("Тяга в планке с гантелью", MuscleGroups.SHOULDERS, ExerciseKind.WEIGHT_REPS),

        // ── Руки (13) ───────────────────────────────────────────────
        ExerciseSpec("Сгибания на бицепс с гантелями", MuscleGroups.ARMS, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Молотковые сгибания", MuscleGroups.ARMS, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Разгибания на трицепс с гантелью", MuscleGroups.ARMS, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Французский жим с гантелью", MuscleGroups.ARMS, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Концентрированные сгибания", MuscleGroups.ARMS, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Сгибания с резинкой стоя", MuscleGroups.ARMS, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Разгибания с резинкой", MuscleGroups.ARMS, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Кикбэки с гантелями", MuscleGroups.ARMS, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Отжимания узким хватом", MuscleGroups.ARMS, ExerciseKind.REPS),
        ExerciseSpec("Сгибания Зоттмана", MuscleGroups.ARMS, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Разгибания за головой с гантелью", MuscleGroups.ARMS, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Сгибания на бицепс сидя", MuscleGroups.ARMS, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Сгибания на бицепс с задержкой", MuscleGroups.ARMS, ExerciseKind.WEIGHT_REPS),

        // ── Кор (15) ────────────────────────────────────────────────
        ExerciseSpec("Планка", MuscleGroups.CORE, ExerciseKind.TIME),
        ExerciseSpec("Боковая планка", MuscleGroups.CORE, ExerciseKind.TIME),
        ExerciseSpec("Скручивания", MuscleGroups.CORE, ExerciseKind.REPS),
        ExerciseSpec("Подъёмы ног лёжа", MuscleGroups.CORE, ExerciseKind.REPS),
        ExerciseSpec("Велосипед", MuscleGroups.CORE, ExerciseKind.TIME),
        ExerciseSpec("Русские скручивания", MuscleGroups.CORE, ExerciseKind.REPS),
        ExerciseSpec("Альпинист", MuscleGroups.CORE, ExerciseKind.TIME),
        ExerciseSpec("Планка с касанием плеч", MuscleGroups.CORE, ExerciseKind.TIME),
        ExerciseSpec("Дровосек с гантелью", MuscleGroups.CORE, ExerciseKind.WEIGHT_REPS),
        ExerciseSpec("Мёртвый жук", MuscleGroups.CORE, ExerciseKind.REPS),
        ExerciseSpec("Удержание лодочка", MuscleGroups.CORE, ExerciseKind.TIME),
        ExerciseSpec("Подъёмы корпуса лёжа", MuscleGroups.CORE, ExerciseKind.REPS),
        ExerciseSpec("Скручивания с касанием носков", MuscleGroups.CORE, ExerciseKind.REPS),
        ExerciseSpec("Диагональные скручивания", MuscleGroups.CORE, ExerciseKind.REPS),
        ExerciseSpec("Подъёмы коленей в висе", MuscleGroups.CORE, ExerciseKind.REPS),

        // ── Кардио (13) ─────────────────────────────────────────────
        ExerciseSpec("Джампинг Джек", MuscleGroups.CARDIO, ExerciseKind.TIME),
        ExerciseSpec("Бег на месте с высоким коленом", MuscleGroups.CARDIO, ExerciseKind.TIME),
        ExerciseSpec("Берпи", MuscleGroups.CARDIO, ExerciseKind.REPS),
        ExerciseSpec("Скалолаз", MuscleGroups.CARDIO, ExerciseKind.TIME),
        ExerciseSpec("Приседания-качалка", MuscleGroups.CARDIO, ExerciseKind.TIME),
        ExerciseSpec("Прыжки со скакалкой без скакалки", MuscleGroups.CARDIO, ExerciseKind.TIME),
        ExerciseSpec("Бег с захлёстом голени", MuscleGroups.CARDIO, ExerciseKind.TIME),
        ExerciseSpec("Прыжки из стороны в сторону", MuscleGroups.CARDIO, ExerciseKind.TIME),
        ExerciseSpec("Шаги с махами руками", MuscleGroups.CARDIO, ExerciseKind.TIME),
        ExerciseSpec("Бокс теней", MuscleGroups.CARDIO, ExerciseKind.TIME),
        ExerciseSpec("Прыжки джек с приседанием", MuscleGroups.CARDIO, ExerciseKind.TIME),
        ExerciseSpec("Спринт на месте", MuscleGroups.CARDIO, ExerciseKind.TIME),
        ExerciseSpec("Прыжки на возвышение", MuscleGroups.CARDIO, ExerciseKind.REPS),

        // ── Мобильность и растяжка (10) ─────────────────────────────
        ExerciseSpec("Поза ребёнка", MuscleGroups.BACK, ExerciseKind.TIME),
        ExerciseSpec("Кошка-корова", MuscleGroups.BACK, ExerciseKind.TIME),
        ExerciseSpec("Собака мордой вниз", MuscleGroups.BACK, ExerciseKind.TIME),
        ExerciseSpec("Поза кобры", MuscleGroups.BACK, ExerciseKind.TIME),
        ExerciseSpec("Наклон к ногам сидя", MuscleGroups.LEGS, ExerciseKind.TIME),
        ExerciseSpec("Бабочка", MuscleGroups.LEGS, ExerciseKind.TIME),
        ExerciseSpec("Поза воина II", MuscleGroups.LEGS, ExerciseKind.TIME),
        ExerciseSpec("Голубь сидя", MuscleGroups.LEGS, ExerciseKind.TIME),
        ExerciseSpec("Скручивание лёжа", MuscleGroups.CORE, ExerciseKind.TIME),
        ExerciseSpec("Наклон в сторону стоя", MuscleGroups.CORE, ExerciseKind.TIME),
    )

    val programs: List<ProgramSpec> = listOf(
        // ── Существующие (имена не менять!) ──
        ProgramSpec(
            name = "Фулбади 3 дня",
            category = WorkoutCategory.STRENGTH,
            level = WorkoutLevel.MEDIUM,
            note = "Классический сплит: верх, низ, кор+кардио. Без оборудования.",
            days = listOf(
                DaySpec(
                    name = "День A — верх тела",
                    exercises = listOf(
                        ProgramExerciseSpec("Отжимания классические", 3, 8, 12),
                        ProgramExerciseSpec("Тяга гантели в наклоне", 3, 10, 12),
                        ProgramExerciseSpec("Пике-отжимания", 3, 6, 10),
                        ProgramExerciseSpec("Планка", 3, targetSeconds = 40),
                    ),
                ),
                DaySpec(
                    name = "День B — низ тела",
                    exercises = listOf(
                        ProgramExerciseSpec("Приседания", 3, 15, 20),
                        ProgramExerciseSpec("Выпады", 3, 10, 12),
                        ProgramExerciseSpec("Ягодичный мост", 3, 15, 20),
                        ProgramExerciseSpec("Подъёмы на носки", 3, 15, 20),
                    ),
                ),
                DaySpec(
                    name = "День C — кор и кардио",
                    exercises = listOf(
                        ProgramExerciseSpec("Берпи", 3, 8, 10),
                        ProgramExerciseSpec("Скалолаз", 3, targetSeconds = 30),
                        ProgramExerciseSpec("Скручивания", 3, 15, 20),
                        ProgramExerciseSpec("Боковая планка", 2, targetSeconds = 30),
                    ),
                ),
            ),
        ),
        ProgramSpec(
            name = "Утро 15 минут",
            category = WorkoutCategory.CARDIO,
            level = WorkoutLevel.BEGINNER,
            note = "Короткая зарядка без оборудования — для каждого дня.",
            days = listOf(
                DaySpec(
                    name = "Утренний круг",
                    exercises = listOf(
                        ProgramExerciseSpec("Джампинг Джек", 2, targetSeconds = 45, restSeconds = 30),
                        ProgramExerciseSpec("Приседания", 2, 15, 20, restSeconds = 30),
                        ProgramExerciseSpec("Отжимания с колен", 2, 8, 12, restSeconds = 30),
                        ProgramExerciseSpec("Планка", 2, targetSeconds = 30, restSeconds = 30),
                    ),
                ),
            ),
        ),
        ProgramSpec(
            name = "Сила с гантелями",
            category = WorkoutCategory.STRENGTH,
            level = WorkoutLevel.MEDIUM,
            note = "Фулбади с гантелями: всё, что нужно для домашней силовой.",
            days = listOf(
                DaySpec(
                    name = "Фулбади",
                    exercises = listOf(
                        ProgramExerciseSpec("Гоблет-присед с гантелью", 3, 10, 12),
                        ProgramExerciseSpec("Румынская тяга с гантелями", 3, 10, 12),
                        ProgramExerciseSpec("Жим гантелей стоя", 3, 8, 12),
                        ProgramExerciseSpec("Тяга гантели в наклоне", 3, 10, 12),
                        ProgramExerciseSpec("Сгибания на бицепс с гантелями", 3, 10, 12),
                        ProgramExerciseSpec("Разгибания на трицепс с гантелью", 3, 10, 12),
                    ),
                ),
            ),
        ),
        // ── Новые ──
        ProgramSpec(
            name = "Верх/Низ 4 дня",
            category = WorkoutCategory.STRENGTH,
            level = WorkoutLevel.ADVANCED,
            note = "Сплит для роста силы: два дня на верх, два на низ.",
            days = listOf(
                DaySpec(
                    name = "День A — верх (грудь/спина)",
                    exercises = listOf(
                        ProgramExerciseSpec("Отжимания классические", 4, 8, 12),
                        ProgramExerciseSpec("Тяга гантели одной рукой с опорой", 3, 10, 12),
                        ProgramExerciseSpec("Подтягивания", 3, 5, 8, restSeconds = 90),
                        ProgramExerciseSpec("Тяга резинки к поясу", 3, 12, 15),
                        ProgramExerciseSpec("Планка", 3, targetSeconds = 45),
                    ),
                ),
                DaySpec(
                    name = "День B — низ",
                    exercises = listOf(
                        ProgramExerciseSpec("Приседания", 4, 15, 20),
                        ProgramExerciseSpec("Румынская тяга с гантелями", 3, 10, 12),
                        ProgramExerciseSpec("Болгарские выпады", 3, 10, 12),
                        ProgramExerciseSpec("Ягодичный мост", 3, 15, 20),
                        ProgramExerciseSpec("Подъёмы на носки", 4, 15, 20),
                    ),
                ),
                DaySpec(
                    name = "День C — верх (плечи/руки)",
                    exercises = listOf(
                        ProgramExerciseSpec("Пике-отжимания", 3, 6, 10),
                        ProgramExerciseSpec("Жим Арнольда", 3, 8, 12),
                        ProgramExerciseSpec("Махи гантелями в стороны", 3, 12, 15),
                        ProgramExerciseSpec("Сгибания на бицепс с гантелями", 3, 10, 12),
                        ProgramExerciseSpec("Французский жим с гантелью", 3, 10, 12),
                        ProgramExerciseSpec("Боковая планка", 2, targetSeconds = 30),
                    ),
                ),
                DaySpec(
                    name = "День D — низ + кардио",
                    exercises = listOf(
                        ProgramExerciseSpec("Приседания с выпрыгиванием", 3, 10, 15),
                        ProgramExerciseSpec("Боковые выпады", 3, 10, 12),
                        ProgramExerciseSpec("Стульчик у стены", 3, targetSeconds = 45),
                        ProgramExerciseSpec("Русские скручивания", 3, 15, 20),
                        ProgramExerciseSpec("Джампинг Джек", 3, targetSeconds = 60),
                    ),
                ),
            ),
        ),
        ProgramSpec(
            name = "Пресс за 10 минут",
            category = WorkoutCategory.STRENGTH,
            level = WorkoutLevel.BEGINNER,
            note = "Короткий круг на кор — можно после любой тренировки.",
            days = listOf(
                DaySpec(
                    name = "Круг на пресс",
                    exercises = listOf(
                        ProgramExerciseSpec("Скручивания", 3, 15, 20, restSeconds = 30),
                        ProgramExerciseSpec("Подъёмы ног лёжа", 3, 10, 15, restSeconds = 30),
                        ProgramExerciseSpec("Русские скручивания", 3, 15, 20, restSeconds = 30),
                        ProgramExerciseSpec("Планка", 3, targetSeconds = 40, restSeconds = 30),
                        ProgramExerciseSpec("Велосипед", 3, targetSeconds = 30, restSeconds = 30),
                    ),
                ),
            ),
        ),
        ProgramSpec(
            name = "HIIT жиросжигание",
            category = WorkoutCategory.CARDIO,
            level = WorkoutLevel.ADVANCED,
            note = "Круговая с коротким отдыхом — 2 разных дня.",
            days = listOf(
                DaySpec(
                    name = "Круг 1",
                    exercises = listOf(
                        ProgramExerciseSpec("Берпи", 3, 8, 10, restSeconds = 30),
                        ProgramExerciseSpec("Скалолаз", 3, targetSeconds = 30, restSeconds = 30),
                        ProgramExerciseSpec("Приседания с выпрыгиванием", 3, 12, 15, restSeconds = 30),
                        ProgramExerciseSpec("Джампинг Джек", 3, targetSeconds = 45, restSeconds = 30),
                        ProgramExerciseSpec("Отжимания с колен", 3, 10, 15, restSeconds = 30),
                        ProgramExerciseSpec("Бег на месте с высоким коленом", 3, targetSeconds = 45, restSeconds = 30),
                    ),
                ),
                DaySpec(
                    name = "Круг 2",
                    exercises = listOf(
                        ProgramExerciseSpec("Прыжки со скакалкой без скакалки", 3, targetSeconds = 45, restSeconds = 30),
                        ProgramExerciseSpec("Альпинист", 3, targetSeconds = 40, restSeconds = 30),
                        ProgramExerciseSpec("Бокс теней", 3, targetSeconds = 45, restSeconds = 30),
                        ProgramExerciseSpec("Берпи", 3, 8, 10, restSeconds = 30),
                        ProgramExerciseSpec("Прыжки из стороны в сторону", 3, targetSeconds = 40, restSeconds = 30),
                    ),
                ),
            ),
        ),
        ProgramSpec(
            name = "Подтягивания с нуля",
            category = WorkoutCategory.STRENGTH,
            level = WorkoutLevel.BEGINNER,
            note = "Прогрессия к первому подтягиванию и дальше.",
            days = listOf(
                DaySpec(
                    name = "День 1 — негативы",
                    exercises = listOf(
                        ProgramExerciseSpec("Негативные подтягивания", 4, 3, 5, restSeconds = 90),
                        ProgramExerciseSpec("Австралийские подтягивания", 3, 8, 12),
                        ProgramExerciseSpec("Подъёмы коленей в висе", 3, 8, 12),
                        ProgramExerciseSpec("Вис на турнике", 3, targetSeconds = 20, restSeconds = 90),
                    ),
                ),
                DaySpec(
                    name = "День 2 — объём",
                    exercises = listOf(
                        ProgramExerciseSpec("Подтягивания с резинкой", 4, 5, 8, restSeconds = 90),
                        ProgramExerciseSpec("Австралийские подтягивания", 3, 10, 12),
                        ProgramExerciseSpec("Сгибания на бицепс с гантелями", 3, 10, 12),
                        ProgramExerciseSpec("Вис на турнике", 3, targetSeconds = 25, restSeconds = 90),
                    ),
                ),
            ),
        ),
        ProgramSpec(
            name = "100 отжиманий",
            category = WorkoutCategory.STRENGTH,
            level = WorkoutLevel.MEDIUM,
            note = "Прогрессия к сотне отжиманий за подход.",
            days = listOf(
                DaySpec(
                    name = "День 1 — база",
                    exercises = listOf(
                        ProgramExerciseSpec("Отжимания с колен", 4, 10, 15),
                        ProgramExerciseSpec("Отжимания классические", 3, 5, 8, restSeconds = 90),
                        ProgramExerciseSpec("Планка", 3, targetSeconds = 40),
                    ),
                ),
                DaySpec(
                    name = "День 2 — объём",
                    exercises = listOf(
                        ProgramExerciseSpec("Отжимания классические", 5, 8, 12, restSeconds = 90),
                        ProgramExerciseSpec("Отжимания широким хватом", 3, 8, 12),
                        ProgramExerciseSpec("Боковая планка", 2, targetSeconds = 30),
                    ),
                ),
            ),
        ),
        ProgramSpec(
            name = "Вечерний кор",
            category = WorkoutCategory.STRENGTH,
            level = WorkoutLevel.BEGINNER,
            note = "Спокойный круг на кор перед сном.",
            days = listOf(
                DaySpec(
                    name = "Вечерний круг",
                    exercises = listOf(
                        ProgramExerciseSpec("Мёртвый жук", 3, 10, 12, restSeconds = 30),
                        ProgramExerciseSpec("Обратная планка", 3, targetSeconds = 30, restSeconds = 30),
                        ProgramExerciseSpec("Удержание лодочка", 3, targetSeconds = 20, restSeconds = 30),
                        ProgramExerciseSpec("Супермен", 3, targetSeconds = 30, restSeconds = 30),
                        ProgramExerciseSpec("Боковая планка", 2, targetSeconds = 25, restSeconds = 30),
                    ),
                ),
            ),
        ),

        ProgramSpec(
            name = "Йога для спины",
            note = "Мягкая практика на подвижность позвоночника — без инвентаря.",
            category = WorkoutCategory.YOGA,
            level = WorkoutLevel.ANY,
            days = listOf(
                DaySpec(
                    name = "День 1 — мягкий старт",
                    exercises = listOf(
                        ProgramExerciseSpec("Кошка-корова", 3, targetSeconds = 40, restSeconds = 20),
                        ProgramExerciseSpec("Поза ребёнка", 3, targetSeconds = 40, restSeconds = 20),
                        ProgramExerciseSpec("Наклон к ногам сидя", 3, targetSeconds = 40, restSeconds = 20),
                        ProgramExerciseSpec("Скручивание лёжа", 3, targetSeconds = 30, restSeconds = 20),
                    ),
                ),
                DaySpec(
                    name = "День 2 — раскрытие",
                    exercises = listOf(
                        ProgramExerciseSpec("Собака мордой вниз", 4, targetSeconds = 30, restSeconds = 25),
                        ProgramExerciseSpec("Поза кобры", 3, targetSeconds = 30, restSeconds = 20),
                        ProgramExerciseSpec("Голубь сидя", 3, targetSeconds = 45, restSeconds = 25),
                        ProgramExerciseSpec("Скручивание лёжа", 3, targetSeconds = 30, restSeconds = 20),
                    ),
                ),
                DaySpec(
                    name = "День 3 — баланс",
                    exercises = listOf(
                        ProgramExerciseSpec("Поза воина II", 3, targetSeconds = 40, restSeconds = 25),
                        ProgramExerciseSpec("Бабочка", 3, targetSeconds = 60, restSeconds = 20),
                        ProgramExerciseSpec("Наклон к ногам сидя", 3, targetSeconds = 45, restSeconds = 20),
                        ProgramExerciseSpec("Поза ребёнка", 3, targetSeconds = 60, restSeconds = 20),
                    ),
                ),
            ),
        ),
        ProgramSpec(
            name = "Растяжка перед сном",
            note = "Спокойный круг на всё тело: снимает напряжение после дня.",
            category = WorkoutCategory.STRETCH,
            level = WorkoutLevel.ANY,
            days = listOf(
                DaySpec(
                    name = "Вечерний круг",
                    exercises = listOf(
                        ProgramExerciseSpec("Поза ребёнка", 3, targetSeconds = 60, restSeconds = 15),
                        ProgramExerciseSpec("Наклон к ногам сидя", 3, targetSeconds = 60, restSeconds = 15),
                        ProgramExerciseSpec("Бабочка", 3, targetSeconds = 60, restSeconds = 15),
                        ProgramExerciseSpec("Скручивание лёжа", 3, targetSeconds = 45, restSeconds = 15),
                        ProgramExerciseSpec("Голубь сидя", 3, targetSeconds = 45, restSeconds = 15),
                    ),
                ),
            ),
        ),
    )

    fun toExerciseEntities(): List<ExerciseEntity> =
        exercises.map { ExerciseEntity(name = it.name, muscleGroup = it.muscleGroup, kind = it.kind) }

    /**
     * Идемпотентное наполнение: вставляет только отсутствующие по имени
     * упражнения и программы. Данные пользователей не затрагиваются.
     */
    suspend fun seed(
        exerciseDao: ExerciseDao,
        programDao: ProgramDao,
        extraExercises: List<ExerciseSpec> = emptyList(),
        renames: List<Pair<String, String>> = emptyList(),
    ) {
        // Починка регистра групп у ранее добавленных упражнений.
        exerciseDao.normalizeGroups()
        val existingExerciseNames = exerciseDao.search("").mapTo(mutableSetOf()) { it.name }

        // Перевод названий: EN-имена в базе переименовываем в русские.
        // Если русское имя уже есть в базе — удаляем английский дубликат.
        renames.forEach { (from, to) ->
            if (to != from && from in existingExerciseNames) {
                if (to !in existingExerciseNames) {
                    exerciseDao.renameExercise(from, to)
                    existingExerciseNames.remove(from)
                    existingExerciseNames.add(to)
                } else {
                    exerciseDao.deleteSystemExercise(from)
                    existingExerciseNames.remove(from)
                }
            }
        }

        val missing = (exercises + extraExercises)
            .filter { it.name !in existingExerciseNames }
            .map { ExerciseEntity(name = it.name, muscleGroup = it.muscleGroup, kind = it.kind) }
        if (missing.isNotEmpty()) {
            exerciseDao.insertAll(missing)
        }

        val byName = exerciseDao.search("").associateBy { it.name }
        val existingPrograms = programDao.getAll().associateBy { it.name }

        // Метаданные каталога: у программ, созданных до v1.5, колонки пустые.
        // Заполняем по имени из встроенного набора, не трогая заданное вручную.
        programs.forEach { spec ->
            val stored = existingPrograms[spec.name] ?: return@forEach
            if (stored.category.isBlank() || stored.level.isBlank()) {
                programDao.updateProgram(
                    stored.copy(
                        category = stored.category.ifBlank { spec.category.id },
                        level = stored.level.ifBlank { spec.level.id },
                    )
                )
            }
        }

        programs.filter { it.name !in existingPrograms }.forEach { spec ->
            val programId = programDao.insertProgram(
                ProgramEntity(
                    name = spec.name,
                    note = spec.note,
                    category = spec.category.id,
                    level = spec.level.id,
                )
            )
            spec.days.forEachIndexed { dayIndex, daySpec ->
                val dayId = programDao.insertDay(
                    ProgramDayEntity(programId = programId, name = daySpec.name, position = dayIndex)
                )
                val rows = daySpec.exercises.mapIndexedNotNull { index, exSpec ->
                    val exercise = byName[exSpec.exerciseName] ?: return@mapIndexedNotNull null
                    ProgramExerciseEntity(
                        dayId = dayId,
                        exerciseId = exercise.id,
                        position = index,
                        targetSets = exSpec.targetSets,
                        targetRepsMin = exSpec.targetRepsMin,
                        targetRepsMax = exSpec.targetRepsMax,
                        targetSeconds = exSpec.targetSeconds,
                        restSeconds = exSpec.restSeconds,
                    )
                }
                programDao.insertDayExercises(rows)
            }
        }
    }
}
