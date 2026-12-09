package com.homefit.app.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.ArrowOutward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.SportsGymnastics
import androidx.compose.material.icons.outlined.SportsMartialArts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.homefit.app.domain.coach.CoachCategory
import com.homefit.app.domain.coach.CoachTip
import com.homefit.app.domain.content.ExerciseContent
import com.homefit.app.domain.model.MuscleGroups
import com.homefit.app.ui.Routes
import com.homefit.app.ui.motion.components.CountUpText
import com.homefit.app.ui.motion.pressScale
import com.homefit.app.ui.motion.rememberPressSource
import com.homefit.app.ui.motion.staggerIn
import com.homefit.app.ui.theme.Fit
import com.homefit.app.ui.theme.Themes
import com.homefit.app.util.Formatters
import java.time.LocalDate
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(navController: NavController, onOpenTab: (String) -> Unit) {
    val vm: TodayViewModel = viewModel()
    val state by vm.state.collectAsState()
    val themeId by vm.themeId.collectAsState()
    val themeMode by vm.themeMode.collectAsState()
    val keyboardHideSeconds by vm.keyboardHideSeconds.collectAsState()
    var showThemePicker by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        // Верхний inset уже применён в HomeFitRoot вокруг NavHost.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        if (state.loading) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = Fit.Space.xl, end = Fit.Space.xl, top = Fit.Space.m,
                bottom = Fit.navBarClearance,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Приветствие + палитра тем
            item {
                val hour = LocalTime.now().hour
                val greeting = when {
                    hour < 6 -> "Доброй ночи"
                    hour < 12 -> "Доброе утро"
                    hour < 18 -> "Добрый день"
                    else -> "Добрый вечер"
                }
                Row(verticalAlignment = Alignment.Top, modifier = Modifier.staggerIn(0)) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "$greeting 👋",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            Formatters.fullDate(System.currentTimeMillis()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { showThemePicker = true }) {
                        Icon(
                            Icons.Outlined.Palette,
                            contentDescription = "Настройки",
                            tint = Fit.accentText(),
                        )
                    }
                }
            }

            // Неделя: заголовок, стрик и лента дней
            item {
                Column(Modifier.staggerIn(1)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Эта неделя",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        if (state.weekStreak > 0) {
                            Surface(
                                shape = Fit.pill,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        "${state.weekStreak} нед. подряд",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(start = 5.dp),
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    WeekStrip(state.weekDone)
                }
            }

            // Пора взвеситься: вес за эту неделю ещё не записан
            state.weightBanner?.let { banner ->
                item {
                    WeightBannerCard(
                        banner = banner,
                        onClick = { onOpenTab(Routes.WEIGHT) },
                    )
                }
            }

            // Активная тренировка
            state.activeWorkoutId?.let { activeId ->
                item {
                    val src = rememberPressSource()
                    Card(
                        onClick = { navController.navigate(Routes.session(activeId)) },
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer
                        ),
                        shape = Fit.card,
                        interactionSource = src,
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressScale(src)
                            .staggerIn(2),
                    ) {
                        Row(
                            Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Outlined.PlayArrow,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                            Column(Modifier.padding(start = 14.dp)) {
                                Text(
                                    "Продолжить тренировку",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                                Text(
                                    state.activeWorkoutName ?: "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                        }
                    }
                }
            }

            // Тренировка дня — hero-карточка с фото
            val daily = state.daily
            if (daily != null && state.activeWorkoutId == null) {
                item {
                    WorkoutOfDayCard(
                        daily = daily,
                        onStart = {
                            vm.startProgramDay(daily.dayId, daily.dayName) { id ->
                                navController.navigate(Routes.session(id))
                            }
                        },
                        onOpen = { navController.navigate(Routes.programEditor(daily.programId)) },
                        modifier = Modifier.staggerIn(3),
                    )
                }
            }

            // Советы тренера на сегодня — из истории, без случайности.
            if (state.coachTips.isNotEmpty()) {
                item {
                    CoachOfDayCard(
                        tips = state.coachTips,
                        modifier = Modifier.staggerIn(4),
                    )
                }
            }

            // Статистика недели: кольцо цели + объём и время
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        // Высота тянется за системным шрифтом: при 164dp фиксировано
                        // подписи плиток и CTA hero-карточки обрезались на «Крупном».
                        .height(scaledHeight(164.dp))
                        .staggerIn(if (daily != null && state.activeWorkoutId == null) 4 else 3),
                ) {
                    GoalRingCard(
                        done = state.workoutsThisWeek,
                        goal = TodayViewModel.WEEKLY_GOAL,
                        modifier = Modifier.weight(0.86f),
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1.14f)
                            .fillMaxHeight(),
                    ) {
                        StatTile(
                            icon = Icons.Outlined.LocalFireDepartment,
                            iconBg = MaterialTheme.colorScheme.primaryContainer,
                            iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                            // Без веса объём — ноль: показываем повторения, а не
                            // «100 кг» за сто отжиманий.
                            value = if (state.volumeThisWeek > 0) {
                                Formatters.volume(state.volumeThisWeek)
                            } else {
                                state.repsThisWeek.toString()
                            },
                            label = if (state.volumeThisWeek > 0) "кг объём за неделю" else "повторений за неделю",
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            icon = Icons.Outlined.Schedule,
                            iconBg = MaterialTheme.colorScheme.tertiaryContainer,
                            iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                            value = Formatters.durationShort(state.activeSecondsThisWeek),
                            label = "время активности",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Категории упражнений
            item {
                CategoriesSection(
                    onAll = { navController.navigate(Routes.exercises()) },
                    onGroup = { group -> navController.navigate(Routes.exercises(group)) },
                    modifier = Modifier.staggerIn(5),
                )
            }

            // Быстрые тренировки
            item {
                Text(
                    "Быстрые тренировки",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.staggerIn(6),
                )
            }
            items(state.quickWorkouts, key = { "quick-${it.programId}" }) { qw ->
                QuickWorkoutRow(
                    workout = qw,
                    onOpen = { navController.navigate(Routes.programEditor(qw.programId)) },
                    onStart = {
                        vm.startProgramDay(qw.dayId, qw.title) { id ->
                            navController.navigate(Routes.session(id))
                        }
                    },
                )
            }

            // Моя программа — прогресс по дням
            item {
                val myProgram = state.myProgram
                if (myProgram != null) {
                    MyProgramCard(
                        program = myProgram,
                        onOpen = { navController.navigate(Routes.programEditor(myProgram.programId)) },
                        modifier = Modifier.staggerIn(7),
                    )
                } else {
                    QuickCard(
                        icon = Icons.Outlined.FitnessCenter,
                        iconTint = Fit.muscle(MuscleGroups.LEGS),
                        title = "Выбрать программу",
                        subtitle = "9 готовых и свои — с подсказками прогрессии",
                        onClick = { onOpenTab(Routes.PROGRAMS) },
                        modifier = Modifier.staggerIn(7),
                    )
                }
            }
        }
    }

    if (showThemePicker) {
        SettingsDialog(
            selectedId = themeId,
            themeMode = themeMode,
            keyboardHideSeconds = keyboardHideSeconds,
            onModeChange = { vm.setThemeMode(it) },
            onKeyboardSecondsChange = { vm.setKeyboardHideSeconds(it) },
            onSelect = {
                vm.setTheme(it)
                showThemePicker = false
            },
            onDismiss = { showThemePicker = false },
        )
    }
}

/** Карточка «пора взвеситься»: лаймовая, ведёт на вкладку «Вес». */
@Composable
private fun WeightBannerCard(
    banner: WeightBannerUi,
    onClick: () -> Unit,
) {
    val src = rememberPressSource()
    Card(
        onClick = onClick,
        shape = Fit.card,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        interactionSource = src,
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(src),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp),
        ) {
            Box(
                Modifier
                    .size(46.dp)
                    .background(MaterialTheme.colorScheme.tertiaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.MonitorWeight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
            Column(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp),
            ) {
                Text(
                    if (banner.firstTime) "Начни следить за весом" else "Пора взвеситься",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Text(
                    if (banner.firstTime) {
                        "Первая запись веса займёт 5 секунд — график появится сразу."
                    } else {
                        val last = banner.lastWeightKg?.let { Formatters.weightNum(it) + " кг" } ?: "—"
                        val when_ = banner.lastEntryDate?.let { Formatters.dateShort(it) } ?: ""
                        "Вес за эту неделю ещё не записан. Последний: $last" +
                            if (when_.isNotEmpty()) " · $when_" else ""
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                )
            }
            Box(
                Modifier
                    .size(40.dp)
                    .background(MaterialTheme.colorScheme.tertiaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.ArrowOutward,
                    contentDescription = "Открыть вкладку «Вес»",
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
        }
    }
}

/** Советы тренера на сегодня: заголовок и 2–3 короткие рекомендации из истории. */
@Composable
private fun CoachOfDayCard(tips: List<CoachTip>, modifier: Modifier = Modifier) {
    Surface(
        shape = Fit.card,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.SelfImprovement,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    "Тренер на сегодня",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            tips.forEachIndexed { index, tip ->
                if (index > 0) Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .background(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            when (tip.category) {
                                CoachCategory.REST -> Icons.Outlined.SelfImprovement
                                CoachCategory.TECHNIQUE -> Icons.Outlined.FitnessCenter
                                CoachCategory.NEXT -> Icons.Outlined.PlayArrow
                            },
                            contentDescription = null,
                            tint = Fit.accentText(),
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(start = 10.dp),
                    ) {
                        Text(
                            tip.title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            tip.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Лента Пн–Вс: выполненные дни с галочкой, сегодня — активная карточка. */
@Composable
private fun WeekStrip(doneDays: Set<Int>, modifier: Modifier = Modifier) {
    val today = LocalDate.now()
    val monday = Formatters.mondayOfWeek(today)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = modifier.fillMaxWidth()) {
        (0..6).forEach { i ->
            val date = monday.plusDays(i.toLong())
            WeekDayCell(
                date = date,
                isToday = date == today,
                isDone = date.dayOfWeek.value in doneDays,
                isFuture = date.isAfter(today),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun WeekDayCell(
    date: LocalDate,
    isToday: Boolean,
    isDone: Boolean,
    isFuture: Boolean,
    modifier: Modifier = Modifier,
) {
    val labelColor = if (isToday) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(Fit.cardSmall)
            .background(
                if (isToday) MaterialTheme.colorScheme.tertiaryContainer else Color.Transparent
            )
            .padding(vertical = 10.dp),
    ) {
        Text(
            Formatters.weekdayShort(date),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
            color = labelColor,
        )
        Spacer(Modifier.height(8.dp))
        when {
            isDone -> DayCircle(
                background = MaterialTheme.colorScheme.primary,
                border = null,
            ) {
                Icon(
                    Icons.Outlined.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(13.dp),
                )
            }
            isFuture -> DayCircle(
                background = Color.Transparent,
                border = BorderSpec(
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                    dashed = true,
                ),
            ) {
                Text(
                    date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            else -> DayCircle(
                background = if (isToday) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.08f)
                },
                border = null,
            ) {
                Text(
                    date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isToday) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private data class BorderSpec(val color: Color, val dashed: Boolean)

@Composable
private fun DayCircle(
    background: Color,
    border: BorderSpec?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val dash = remember { PathEffect.dashPathEffect(floatArrayOf(5f, 5f)) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(26.dp)
            .drawBehind {
                if (background != Color.Transparent) {
                    drawCircle(background)
                }
                if (border != null) {
                    drawCircle(
                        color = border.color,
                        style = Stroke(
                            width = 1.4.dp.toPx(),
                            pathEffect = if (border.dashed) dash else null,
                        ),
                    )
                }
            },
    ) { content() }
}

/** Hero-карточка «Тренировка дня»: фото, скрим, мета и лаймовый CTA. */
@Composable
private fun WorkoutOfDayCard(
    daily: WorkoutOfDayUi,
    onStart: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val src = rememberPressSource()
    Card(
        onClick = onOpen,
        shape = Fit.hero,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        interactionSource = src,
        modifier = modifier
            .fillMaxWidth()
            .pressScale(src),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(scaledHeight(236.dp))
        ) {
            val imageUrl = remember(daily.photoExerciseName) {
                daily.photoExerciseName?.let { ExerciseContent.imageUrlFor(it) }
            }
            if (daily.isRestDay) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    MaterialTheme.colorScheme.surfaceContainerHigh,
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Outlined.SelfImprovement,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        modifier = Modifier.size(90.dp),
                    )
                }
            } else if (imageUrl != null) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Fit.heroBrush()),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Outlined.FitnessCenter,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f),
                        modifier = Modifier.size(56.dp),
                    )
                }
            }
            // Скрим: читаемость текста поверх фото
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color(0xB3141414),
                            0.55f to Color(0x33141414),
                            1f to Color(0xF0141414),
                        )
                    )
            )
            Column(Modifier.align(Alignment.BottomStart).padding(18.dp)) {
                Surface(
                    shape = Fit.pill,
                    color = if (daily.isRestDay) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primary,
                ) {
                    Text(
                        if (daily.isRestDay) "ДЕНЬ ВОССТАНОВЛЕНИЯ" else "ТРЕНИРОВКА ДНЯ",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (daily.isRestDay) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    daily.dayName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "из программы «${daily.programName}»",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                if (daily.isRestDay) {
                    Text(
                        "Мышцы растут в покое. Сегодня полезны сон, лёгкая растяжка или прогулка.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 2,
                    )
                    Spacer(Modifier.height(14.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(Fit.pill)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable(onClick = onOpen),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "Открыть расписание",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HeroMeta(Icons.Outlined.Schedule, "~${daily.estMinutes} мин")
                        Spacer(Modifier.size(12.dp))
                        HeroMeta(Icons.AutoMirrored.Outlined.ListAlt, Formatters.exercisesCount(daily.exerciseCount))
                        Spacer(Modifier.size(12.dp))
                        HeroMeta(null, daily.categoryLabel)
                    }
                    Spacer(Modifier.height(14.dp))
                    // Лаймовый CTA с круглой тёмной play-кнопкой справа
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(Fit.pill)
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable(onClick = onStart),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "Начать тренировку",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Box(
                            Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 8.dp)
                                .size(40.dp)
                                .background(MaterialTheme.colorScheme.tertiaryContainer, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Outlined.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMeta(icon: ImageVector?, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        icon?.let {
            Icon(
                it,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.size(4.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.9f),
        )
    }
}

/** Тёмная карточка с кольцом цели недели. */
@Composable
private fun GoalRingCard(
    done: Int,
    goal: Int,
    modifier: Modifier = Modifier,
) {
    val frac = (done.toFloat() / goal).coerceIn(0f, 1f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(Fit.card)
            .background(MaterialTheme.colorScheme.tertiaryContainer)
            .padding(14.dp),
    ) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            // Кольцо — всегда квадрат по меньшей из сторон, иначе рисуется овалом.
            val side = minOf(maxWidth, maxHeight)
            Box(Modifier.size(side).align(Alignment.Center)) {
                GoalRing(
                    progress = frac,
                    track = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.14f),
                    color = MaterialTheme.colorScheme.primary,
                ) {
                    CountUpText(
                        value = done,
                        format = { "$it" },
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }
        }
        Text(
            "Цель недели",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
        )
        Text(
            "$done из $goal тренировок",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.7f),
        )
    }
}

/** Кольцо прогресса (по образцу RestRing из экрана тренировки). */
@Composable
private fun GoalRing(
    progress: Float,
    track: Color,
    color: Color,
    modifier: Modifier = Modifier,
    strokeWidth: androidx.compose.ui.unit.Dp = 10.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val animated by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 60f),
        label = "goalRing",
    )
    Box(modifier.fillMaxSize()) {
        Canvas(
            Modifier
                .matchParentSize()
                .padding(6.dp)
        ) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = track,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        Box(
            Modifier.matchParentSize(),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

/** Белая плитка статистики: иконка в цветном квадрате, крупное значение. */
@Composable
private fun StatTile(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(Fit.card)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(30.dp)
                    .clip(Fit.cardSmall)
                    .background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(17.dp))
            }
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        Spacer(Modifier.weight(1f))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Высота блока под системный масштаб шрифта: базовое значение при 1.0,
 * линейно выше. Фиксированные dp при «Крупном» шрифте режут подписи внутри
 * карточек, а тянуть контейнеры на весах в неограниченной высоте нельзя.
 */
@Composable
private fun scaledHeight(base: Dp): Dp {
    val fontScale = LocalDensity.current.fontScale.coerceIn(1f, 2f)
    return (base.value * fontScale).dp
}

/** Чипы категорий упражнений с цветовым кодированием групп мышц. */
@Composable
private fun CategoriesSection(
    onAll: () -> Unit,
    onGroup: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Категории",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onAll) { Text("Все", color = Fit.accentText()) }
        }
        Spacer(Modifier.height(4.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(MuscleGroups.all, key = { it }) { group ->
                val color = Fit.muscle(group)
                Surface(
                    onClick = { onGroup(group) },
                    shape = Fit.pill,
                    color = color.copy(alpha = 0.14f),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                    ) {
                        Box(
                            Modifier
                                .size(28.dp)
                                .background(color, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                categoryIcon(group),
                                contentDescription = null,
                                tint = Fit.onMuscle(group),
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        Text(
                            MuscleGroups.label(group),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Иконка чипа категории — у каждой группы мышц своя. */
private fun categoryIcon(group: String): ImageVector = when (group) {
    MuscleGroups.CHEST -> Icons.Outlined.FitnessCenter
    MuscleGroups.BACK -> Icons.Outlined.SportsGymnastics
    MuscleGroups.LEGS -> Icons.Outlined.DirectionsWalk
    MuscleGroups.SHOULDERS -> Icons.Outlined.AccessibilityNew
    MuscleGroups.ARMS -> Icons.Outlined.SportsMartialArts
    MuscleGroups.CORE -> Icons.Outlined.SelfImprovement
    else -> Icons.Outlined.Favorite
}

/** Карточка быстрой тренировки с превью и play-кнопкой старта. */
@Composable
private fun QuickWorkoutRow(
    workout: QuickWorkoutUi,
    onOpen: () -> Unit,
    onStart: () -> Unit,
) {
    val src = rememberPressSource()
    val accent = Fit.muscle(workout.categoryGroup)
    Card(
        onClick = onOpen,
        shape = Fit.card,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        interactionSource = src,
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(src),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp),
        ) {
            val imageUrl = remember(workout.photoExerciseName) {
                workout.photoExerciseName?.let { ExerciseContent.imageUrlFor(it) }
            }
            Box(
                Modifier
                    .size(72.dp)
                    .clip(Fit.cardSmall),
                contentAlignment = Alignment.Center,
            ) {
                if (imageUrl != null) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Outlined.FitnessCenter,
                            contentDescription = null,
                            tint = accent,
                        )
                    }
                }
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(
                    workout.categoryLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
                Text(
                    workout.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 3.dp),
                ) {
                    Icon(
                        Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        "~${workout.estMinutes} мин",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 3.dp),
                    )
                    Spacer(Modifier.size(10.dp))
                    Icon(
                        Icons.AutoMirrored.Outlined.ListAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        "${workout.exerciseCount} упр.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 3.dp),
                    )
                }
            }
            Box(
                Modifier
                    .size(48.dp)
                    .clickable(onClick = onStart),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .background(MaterialTheme.colorScheme.tertiaryContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Outlined.PlayArrow,
                        contentDescription = "Начать «${workout.title}»",
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }
        }
    }
}

/** Лаймовая карточка активной программы с прогрессом по дням. */
@Composable
private fun MyProgramCard(
    program: MyProgramUi,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val frac = if (program.totalDays > 0) {
        program.doneDays.toFloat() / program.totalDays
    } else 0f
    Box(
        modifier
            .fillMaxWidth()
            .clip(Fit.card)
            .background(MaterialTheme.colorScheme.primary)
            .clickable(onClick = onOpen)
            .padding(20.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = Fit.pill, color = MaterialTheme.colorScheme.tertiaryContainer) {
                    Text(
                        Formatters.daysCount(program.totalDays).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier
                        .size(42.dp)
                        .background(MaterialTheme.colorScheme.tertiaryContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Outlined.ArrowOutward,
                        contentDescription = "Открыть программу",
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                program.name,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary,
            )
            program.nextDayName?.let { next ->
                Text(
                    "Далее: $next",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Прогресс",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "${program.doneDays} / ${program.totalDays}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(Fit.pill)
                    .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f)),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(frac.coerceAtLeast(0.02f))
                        .height(8.dp)
                        .clip(Fit.pill)
                        .background(MaterialTheme.colorScheme.onPrimary)
                )
            }
        }
    }
}

@Composable
private fun QuickCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val src = rememberPressSource()
    Card(
        onClick = onClick,
        shape = Fit.card,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        interactionSource = src,
        modifier = modifier
            .fillMaxWidth()
            .pressScale(src),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(iconTint.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
            }
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Настройки: автоскрытие клавиатуры на полях подхода и тема оформления.
 * Клавиатура — первым блоком: чаще всего открывают именно за ней.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsDialog(
    selectedId: String,
    themeMode: String,
    keyboardHideSeconds: Int,
    onModeChange: (String) -> Unit,
    onKeyboardSecondsChange: (Int) -> Unit,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Настройки") },
        text = {
            Column {
                Text(
                    "Клавиатура при вводе подхода",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    "Закроется сама через выбранное время и вернётся при тапе по полю.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.homefit.app.data.SettingsRepository.KEYBOARD_HIDE_OPTIONS.forEach { seconds ->
                        FilterChip(
                            selected = keyboardHideSeconds == seconds,
                            onClick = { onKeyboardSecondsChange(seconds) },
                            label = {
                                Text(if (seconds == 0) "Не скрывать" else "$seconds с")
                            },
                        )
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 10.dp))
                // Режим оформления — без него светлые темы не видно в тёмном режиме.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                ) {
                    FilterChip(
                        selected = themeMode == "system",
                        onClick = { onModeChange("system") },
                        label = { Text("Системная") },
                    )
                    FilterChip(
                        selected = themeMode == "light",
                        onClick = { onModeChange("light") },
                        label = { Text("Светлая") },
                    )
                    FilterChip(
                        selected = themeMode == "dark",
                        onClick = { onModeChange("dark") },
                        label = { Text("Тёмная") },
                    )
                }
                androidx.compose.foundation.lazy.LazyColumn(
                    // Высота по содержимому: фиксированные 320dp не влезали
                    // на маленьких экранах и обрезали список тем.
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(Themes.all, key = { it.id }) { theme ->
                        ThemeRow(
                            theme = theme,
                            selected = theme.id == selectedId,
                            onSelect = { onSelect(theme.id) },
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть") }
        },
    )
}

@Composable
private fun ThemeRow(
    theme: com.homefit.app.ui.theme.AppTheme,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val src = rememberPressSource()
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 400f),
        label = "themeRowBg",
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(src)
            .clip(RoundedCornerShape(12.dp))
            // selectable + RadioButton: TalkBack объявляет выбор, а не просто
            // «Тема, двойное нажатие» для всех строк списка.
            .selectable(
                selected = selected,
                interactionSource = src,
                indication = null,
                role = Role.RadioButton,
                onClick = onSelect,
            )
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(modifier = Modifier.padding(end = 12.dp)) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .padding(2.dp)
                    .background(theme.preview, CircleShape),
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .padding(2.dp)
                    .background(theme.dark.primary, CircleShape),
            )
        }
        Text(
            theme.label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.weight(1f),
        )
        AnimatedVisibility(
            visible = selected,
            enter = scaleIn(spring(dampingRatio = 0.5f, stiffness = 400f)) + fadeIn(),
            exit = scaleOut() + fadeOut(),
        ) {
            Icon(
                Icons.Outlined.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}
