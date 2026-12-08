package com.homefit.app.ui.session

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.homefit.app.ui.motion.LocalMotionEnabled
import com.homefit.app.ui.motion.components.CountUpText
import com.homefit.app.ui.motion.components.HoldButton
import com.homefit.app.ui.theme.Fit
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavController
import androidx.core.content.ContextCompat
import com.homefit.app.data.db.entities.ExerciseEntity
import com.homefit.app.data.db.entities.ExerciseKind
import com.homefit.app.data.db.entities.WorkoutSetEntity
import com.homefit.app.domain.coach.CoachCategory
import com.homefit.app.domain.coach.CoachTip
import com.homefit.app.domain.progression.ProgressionSuggestion
import com.homefit.app.ui.components.ExercisePickerDialog
import com.homefit.app.util.Formatters
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionScreen(navController: NavController, workoutId: Long) {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as Application
    val vm: SessionViewModel = viewModel(
        key = "session-$workoutId",
        factory = viewModelFactory {
            initializer { SessionViewModel(app, workoutId) }
        },
    )
    val state by vm.state.collectAsState()

    // Экран не гаснет, пока открыт экран тренировки.
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    // Разрешение на уведомления (Android 13+), чтобы «отдых закончен» дошёл.
    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // rememberSaveable: поворот экрана не должен закрывать диалоги и стирать
    // наполовину введённый вес.
    var showFinishDialog by rememberSaveable { mutableStateOf(false) }
    // Диалог подтверждения всплывает, пока палец ещё на кнопке: отпускание
    // прилетает уже по затемнению и мгновенно его закрывает. Метка времени
    // глушит такие «фантомные» закрытия первые 350 мс.
    var finishOpenedAt by rememberSaveable { mutableLongStateOf(0L) }
    var showPicker by rememberSaveable { mutableStateOf(false) }
    var detailExerciseId by rememberSaveable { mutableStateOf<Long?>(null) }
    val detailExercise = detailExerciseId?.let { id -> state.allExercises.firstOrNull { it.id == id } }

    Scaffold(
        // Верхний inset уже применён в HomeFitRoot вокруг NavHost.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            SessionHeader(
                title = state.workoutName.ifEmpty { "Тренировка" },
                onBack = { navController.popBackStack() },
            ) {
                // Тикающие часы — отдельный композабл: посекундная
                // рекомпозиция не задевает список карточек.
                ElapsedText(vm)
            }
        },
        bottomBar = {
            Surface(
                tonalElevation = 3.dp,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            ) {
                Column(
                    Modifier
                        .navigationBarsPadding()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RestArea(vm)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HoldButton(
                            label = "Отмена",
                            onConfirm = {
                                vm.discardWorkout()
                                navController.popBackStack()
                            },
                            modifier = Modifier.weight(1f),
                        )
                        HoldButton(
                            label = "Завершить тренировку",
                            onConfirm = {
                                finishOpenedAt = android.os.SystemClock.elapsedRealtime()
                                showFinishDialog = true
                            },
                            holdMs = 1800,
                            filledColor = MaterialTheme.colorScheme.primary,
                            filledContentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .weight(2f)
                                .height(52.dp),
                        )
                    }
                }
            }
        },
    ) { padding ->
        if (state.loading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.exercises.isEmpty()) {
                item {
                    Card(Modifier.fillMaxWidth(), shape = Fit.card) {
                        Text(
                            "Пусто. Добавь первое упражнение — и логируй подходы.",
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            } else {
                // Тренер в шапке тренировки: что делать прямо сейчас.
                state.workoutTip?.let { tip ->
                    item(key = "coach-strip") { CoachStrip(tip) }
                }
            }

            items(state.exercises, key = { it.exercise.id }) { item ->
                ExerciseSessionCard(
                    item = item,
                    keyboardHideSeconds = state.keyboardHideSeconds,
                    onAddSet = { reps, seconds, weight ->
                        vm.addSet(item.exercise.id, reps, seconds, weight)
                    },
                    onDeleteSet = { vm.deleteSet(it) },
                    onNameClick = { detailExerciseId = item.exercise.id },
                    onAcceptSuggestion = { vm.acceptSuggestion(item.exercise.id) },
                )
            }

            item {
                androidx.compose.material3.OutlinedButton(
                    onClick = { showPicker = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = Fit.button,
                ) {
                    Text("Добавить упражнение")
                }
            }
        }
    }

    if (showPicker) {
        ExercisePickerDialog(
            exercises = state.allExercises,
            onPick = { exercise ->
                showPicker = false
                vm.addExercise(exercise)
            },
            onDismiss = { showPicker = false },
        )
    }

    if (showFinishDialog) {
        AlertDialog(
            onDismissRequest = {
                if (android.os.SystemClock.elapsedRealtime() - finishOpenedAt > 350L) {
                    showFinishDialog = false
                }
            },
            title = { Text("Завершить тренировку?") },
            text = {
                Text("Тренировка сохранится в историю с тем, что успел записать.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showFinishDialog = false
                    vm.finishWorkout()
                }) { Text("Завершить") }
            },
            dismissButton = {
                TextButton(onClick = { showFinishDialog = false }) { Text("Продолжить") }
            },
        )
    }

    // Итоги после завершения — цифры доезжают пружинным count-up.
    state.summary?.let { summary ->
        AlertDialog(
            // Кнопка «Отлично» — не единственный выход: системный «назад» и тап
            // по затемнению тоже закрывают итоги.
            onDismissRequest = { navController.popBackStack() },
            title = { Text("Готово! 💪") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SummaryRow("Время") { CountUpText(summary.durationSeconds.toInt(), format = { Formatters.duration(it.toLong()) }) }
                    SummaryRow("Подходов") { CountUpText(summary.setsCount) }
                    if (summary.totalVolume > 0) {
                        SummaryRow("Объём") { CountUpText(summary.totalVolume.toInt(), format = { Formatters.volume(it.toDouble()) }) }
                    }
                    if (summary.totalReps > 0) {
                        SummaryRow("Повторений") { CountUpText(summary.totalReps) }
                    }
                    if (summary.totalSeconds > 0) {
                        SummaryRow("Под нагрузкой") { CountUpText(summary.totalSeconds, format = { Formatters.duration(it.toLong()) }) }
                    }
                    summary.note?.let { tip ->
                        Surface(
                            shape = Fit.cardSmall,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(12.dp)) {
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
            },
            confirmButton = {
                TextButton(onClick = { navController.popBackStack() }) { Text("Отлично") }
            },
        )
    }

    // Разрешение на точный будильник отдыха: один раз, по делу, с объяснением.
    if (state.askExactAlarm) {
        AlertDialog(
            onDismissRequest = { vm.dismissExactAlarmAsk() },
            title = { Text("Сигнал конца отдыха") },
            text = {
                Text(
                    "Без разрешения «Будильники и напоминания» система может задержать " +
                        "уведомление на десятки секунд. Разреши — и отдых заканчивается точно."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        runCatching {
                            app.startActivity(
                                Intent(
                                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                    Uri.parse("package:${app.packageName}"),
                                ).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                    vm.dismissExactAlarmAsk()
                }) { Text("Разрешить") }
            },
            dismissButton = {
                TextButton(onClick = { vm.dismissExactAlarmAsk() }) { Text("Позже") }
            },
        )
    }

    com.homefit.app.ui.components.ExerciseDetailSheet(
        exercise = detailExercise,
        onDismiss = { detailExerciseId = null },
    )
}

/**
 * Компактная шапка экрана тренировки: 48dp вместо штатной TopAppBar (штатная
 * растягивалась до ~104dp, когда название дня уезжало на вторую строку).
 * Имя дня разбито на две строки: капсом-метка «ПОНЕДЕЛЬНИК» и сам фокус дня —
 * так влезает весь текст без усечения и списку подходов достаётся ~56dp высоты.
 */
@Composable
private fun SessionHeader(
    title: String,
    onBack: () -> Unit,
    trailing: @Composable () -> Unit,
) {
    val parts = remember(title) { title.split(" · ", limit = 2) }
    val day = if (parts.size == 2) parts[0] else null
    val focus = parts.last()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            // heightIn, а не height: при крупном системном шрифте две строки
            // в 48dp не влезают и вторая обрезается по нижним выносным.
            .heightIn(min = 48.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Назад",
                modifier = Modifier.size(20.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            if (day != null) {
                Text(
                    text = day.uppercase(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 12.sp,
                        lineHeight = 14.sp,
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = focus,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        trailing()
    }
}

@Composable
private fun SummaryRow(label: String, value: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        value()
    }
}

/** Часы тренировки: единственный потребитель секундного потока. */
@Composable
private fun ElapsedText(vm: SessionViewModel) {
    val elapsed by vm.elapsed.collectAsState()
    Text(
        Formatters.duration(elapsed),
        style = Fit.tabular(MaterialTheme.typography.titleMedium),
        modifier = Modifier.padding(end = 16.dp),
    )
}

/** Кольцо отдыха + баннер «Поехали!»: рекомпозиция ограничена этой зоной. */
@Composable
private fun RestArea(vm: SessionViewModel) {
    val rest by vm.rest.collectAsState()
    rest.remaining?.let { remaining ->
        RestRing(
            remaining = remaining,
            total = rest.total,
            onSkip = { vm.skipRest() },
            onAddTime = { vm.startRest(remaining + 15) },
        )
    }
    val motionOn = LocalMotionEnabled.current
    val expandSpec = if (motionOn) spring<IntSize>(dampingRatio = 0.8f, stiffness = 500f) else snap<IntSize>()
    val fadeSpec = if (motionOn) spring<Float>(dampingRatio = 0.8f, stiffness = 500f) else snap<Float>()
    AnimatedVisibility(
        visible = rest.justFinished,
        enter = expandVertically(expandSpec) + fadeIn(fadeSpec),
        exit = shrinkVertically(expandSpec) + fadeOut(fadeSpec),
    ) {
        RestFinishedBanner()
    }
}

@Composable
private fun RestFinishedBanner() {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        shape = Fit.card,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("💪", modifier = Modifier.padding(end = 10.dp))
            Column {
                Text(
                    "Поехали!",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                Text(
                    "Отдых закончен — следующий подход ждёт",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
        }
    }
}

@Composable
private fun RestRing(remaining: Int, total: Int, onSkip: () -> Unit, onAddTime: () -> Unit) {
    val motionOn = LocalMotionEnabled.current
    val progress = if (total > 0) remaining.toFloat() / total else 0f
    // Дуга доезжает до нового остатка на пружине — плавный отсчёт.
    val sweep = remember { Animatable(progress) }
    val sweepSpec = spring<Float>(dampingRatio = 0.6f, stiffness = 200f)
    androidx.compose.runtime.LaunchedEffect(progress, motionOn) {
        if (!motionOn) sweep.snapTo(progress) else sweep.animateTo(progress, sweepSpec)
    }
    val trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    val ringColor = MaterialTheme.colorScheme.primary
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = Fit.card,
        modifier = Modifier.fillMaxWidth(),
    ) {
        // Компактная плашка: кольцо 88dp вместо 120dp, чтобы нижняя панель
        // не съедала половину экрана во время отдыха.
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(88.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(88.dp)) {
                    // Ширина в dp, а не «26f» пикселей, и с отступом на половину
                    // штриха: иначе половину кольца срезает граница канваса.
                    val stroke = 8.dp.toPx()
                    val inset = stroke / 2f
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                    if (sweep.value > 0.005f) {
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * sweep.value,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - stroke, size.height - stroke),
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        Formatters.duration(remaining.toLong()),
                        style = Fit.tabular(MaterialTheme.typography.titleMedium),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        "отдых",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(
                    "Передохни",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    "Следующий подход после паузы",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Row {
                    // Кнопки ниже стандартных 48dp визуально, но зона нажатия
                    // остаётся прежней — Material3 держит минимум интерактивной цели.
                    TextButton(
                        onClick = onAddTime,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) { Text("+15с", style = MaterialTheme.typography.labelLarge) }
                    TextButton(
                        onClick = onSkip,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) { Text("Пропустить", style = MaterialTheme.typography.labelLarge) }
                }
            }
        }
    }
}

@Composable
private fun ExerciseSessionCard(
    item: SessionExerciseUi,
    keyboardHideSeconds: Int,
    onAddSet: (reps: Int?, seconds: Int?, weight: Float?) -> Unit,
    onDeleteSet: (Long) -> Unit,
    onNameClick: () -> Unit,
    onAcceptSuggestion: () -> Unit,
) {
    val accent = Fit.muscle(item.exercise.muscleGroup)
    val done = item.sets.size >= item.target.targetSets
    Card(shape = Fit.card, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(
                Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(accent)
            )
            Column(
                Modifier
                    .weight(1f)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        // Имя — вход в описание техники. Тап по самому тексту
                        // давал цель в одну строку (~24dp); строка-обёртка
                        // держит 48dp и объявляет себя кнопкой.
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable(role = Role.Button, onClick = onNameClick),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                item.exercise.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Surface(
                            shape = Fit.pill,
                            color = Fit.muscleContainer(item.exercise.muscleGroup),
                        ) {
                            Text(
                                item.target.targetText(item.exercise.kind),
                                style = MaterialTheme.typography.labelMedium,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                    Text(
                        "${item.sets.size}/${item.target.targetSets}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (done) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                item.suggestion?.let { suggestion ->
                    SuggestionBanner(
                        suggestion = suggestion,
                        onAccept = if (item.canAccept) onAcceptSuggestion else null,
                    )
                }

                if (item.coachTips.isNotEmpty()) {
                    CoachCard(tips = item.coachTips)
                }

                item.sets.forEachIndexed { index, set ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .background(accent.copy(alpha = 0.14f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "${index + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                color = accent,
                            )
                        }
                        Text(
                            setDisplayText(item.exercise.kind, set),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 12.dp),
                        )
                        IconButton(onClick = { onDeleteSet(set.id) }) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "Удалить подход",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                AddSetRow(item.exercise, item.sets, item.suggestion, keyboardHideSeconds, onAddSet)
            }
        }
    }
}

/** Совет уровня тренировки — «что делать прямо сейчас» — в шапке экрана. */
@Composable
private fun CoachStrip(tip: CoachTip) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = Fit.card,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Outlined.FitnessCenter,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .padding(end = 12.dp)
                    .size(22.dp),
            )
            Column {
                Text(
                    tip.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    tip.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

/**
 * Раскрывающийся блок «Тренер» в карточке упражнения: в свёрнутом виде —
 * самая actionable строка (отдых или «что дальше»), в развёрнутом — все
 * советы: техника, отдых и следующий шаг.
 */
@Composable
private fun CoachCard(tips: List<CoachTip>) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val preview = tips.firstOrNull { it.category != CoachCategory.TECHNIQUE } ?: tips.first()
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Outlined.FitnessCenter,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    "Тренер · ${preview.title}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp),
                )
                Icon(
                    if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                    contentDescription = if (expanded) "Свернуть советы" else "Развернуть советы",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    tips.forEach { tip ->
                        Column {
                            Text(
                                coachCategoryLabel(tip.category),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                            Text(
                                tip.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun coachCategoryLabel(category: CoachCategory): String = when (category) {
    CoachCategory.TECHNIQUE -> "Техника"
    CoachCategory.REST -> "Отдых"
    CoachCategory.NEXT -> "Что дальше"
}

private fun setDisplayText(kind: ExerciseKind, set: WorkoutSetEntity): String = when (kind) {
    ExerciseKind.TIME -> "${set.seconds ?: 0} с"
    ExerciseKind.REPS -> "${set.reps ?: 0} повт."
    ExerciseKind.WEIGHT_REPS -> {
        val weightPart = set.weight?.takeIf { it > 0f }?.let { " · ${Formatters.weight(it)} кг" } ?: ""
        "${set.reps ?: 0} повт.$weightPart"
    }
}

@Composable
private fun SuggestionBanner(suggestion: ProgressionSuggestion, onAccept: (() -> Unit)?) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = Fit.card,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = if (onAccept != null) 4.dp else 12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                Icons.Outlined.Lightbulb,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(end = 8.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(suggestion.headline, style = MaterialTheme.typography.titleSmall)
                Text(
                    suggestion.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // «Принять» пишет новую цель в базу — без этого подсказка остаётся
            // открыткой и повторяется из тренировки в тренировку.
            if (onAccept != null) {
                TextButton(onClick = onAccept) { Text("Принять") }
            }
        }
    }
}

/** Парсинг числа из текста с учётом локальной запятой. */
private fun parseNum(s: String): Float? = s.replace(',', '.').toFloatOrNull()

@Composable
private fun AddSetRow(
    exercise: ExerciseEntity,
    sets: List<WorkoutSetEntity>,
    suggestion: ProgressionSuggestion?,
    keyboardHideSeconds: Int,
    onAddSet: (reps: Int?, seconds: Int?, weight: Float?) -> Unit,
) {
    val lastSet = sets.lastOrNull()

    // Дефолты полей: подсказка прогрессии, иначе последний подход.
    val defaultReps = suggestion?.suggestedReps ?: lastSet?.reps ?: 10
    val defaultSeconds = suggestion?.suggestedSeconds ?: lastSet?.seconds ?: 40
    val defaultWeight = suggestion?.suggestedWeightKg ?: lastSet?.weight ?: 0f

    // Поля перезаполняются после добавления каждого подхода — удобно для серий.
    // rememberSaveable: недопечатанный вес переживает поворот экрана.
    var repsText by rememberSaveable(exercise.id, sets.size) {
        mutableStateOf(defaultReps.toString())
    }
    var secondsText by rememberSaveable(exercise.id, sets.size) {
        mutableStateOf(defaultSeconds.toString())
    }
    var weightText by rememberSaveable(exercise.id, sets.size) {
        mutableStateOf(Formatters.weight(defaultWeight))
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (exercise.kind) {
            ExerciseKind.REPS -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ClearOnFocusNumberField(
                        value = repsText,
                        onValueChange = { repsText = it },
                        label = "Повторы",
                        restoreText = { defaultReps.toString() },
                        autoHideSeconds = keyboardHideSeconds,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = { onAddSet(repsText.toIntOrNull() ?: defaultReps, null, null) },
                        // Пустое поле = «берём дефолт» (прошлое число), нечисловое
                        // раньше записывало подход с reps = null: он рисовался
                        // «0 повт.» и бил по счётчику — кнопка неактивна.
                        enabled = repsText.isBlank() || repsText.toIntOrNull() != null,
                        modifier = Modifier.height(56.dp),
                        shape = Fit.button,
                    ) { Text("Подход") }
                }
            }
            ExerciseKind.TIME -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ClearOnFocusNumberField(
                        value = secondsText,
                        onValueChange = { secondsText = it },
                        label = "Секунды",
                        restoreText = { defaultSeconds.toString() },
                        autoHideSeconds = keyboardHideSeconds,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = { onAddSet(null, secondsText.toIntOrNull() ?: defaultSeconds, null) },
                        enabled = secondsText.isBlank() || secondsText.toIntOrNull() != null,
                        modifier = Modifier.height(56.dp),
                        shape = Fit.button,
                    ) { Text("Подход") }
                }
            }
            ExerciseKind.WEIGHT_REPS -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    // Вес идёт первым: он меняется редко, а повторения — каждый
                    // подход, поэтому их поле стоит ближе к кнопке «Подход».
                    ClearOnFocusNumberField(
                        value = weightText,
                        onValueChange = { weightText = it },
                        label = "Вес, кг",
                        restoreText = { Formatters.weight(defaultWeight) },
                        autoHideSeconds = keyboardHideSeconds,
                        modifier = Modifier.weight(1f),
                    )
                    ClearOnFocusNumberField(
                        value = repsText,
                        onValueChange = { repsText = it },
                        label = "Повторы",
                        restoreText = { defaultReps.toString() },
                        autoHideSeconds = keyboardHideSeconds,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            onAddSet(repsText.toIntOrNull() ?: defaultReps, null, parseNum(weightText) ?: 0f)
                        },
                        // Пустое поле веса — это «без веса», а вот «12,5» в
                        // неправильной раскладке больше не превращается в 0.
                        enabled = (repsText.isBlank() || repsText.toIntOrNull() != null) &&
                            (weightText.isBlank() || parseNum(weightText) != null),
                        modifier = Modifier.height(56.dp),
                        shape = Fit.button,
                    ) { Text("Подход") }
                }
            }
        }
    }
}

/**
 * Числовое поле подхода: при тапе пустеет — прошлое число не приходится
 * стирать руками. Если из поля вышли ничего не введя, возвращаем дефолт,
 * чтобы поле не осталось пустым без причины.
 *
 * Клавиатура живёт [autoHideSeconds] секунд с последнего тапа по полю и
 * закрывается сама: на экране тренировки она закрывает подходы и кнопку
 * «Подход». 0 — не закрывать.
 */
@Composable
private fun ClearOnFocusNumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    restoreText: () -> String,
    autoHideSeconds: Int,
    modifier: Modifier = Modifier,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    var focused by remember { mutableStateOf(false) }
    // Каждый тап перевзводит таймер: после скрытия клавиатура возвращается
    // и снова живёт заданные секунды.
    var tapTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(focused, tapTick, autoHideSeconds) {
        if (!focused) return@LaunchedEffect
        keyboard?.show()
        if (autoHideSeconds > 0) {
            delay(autoHideSeconds * 1000L)
            keyboard?.hide()
        }
    }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = modifier
            .onFocusChanged { state ->
                focused = state.isFocused
                when {
                    state.isFocused -> if (value.isNotEmpty()) onValueChange("")
                    value.isBlank() -> onValueChange(restoreText())
                }
            }
            // Наблюдаем на Initial-проходе, не потребляя событие: собственный
            // обработчик тапа у TextField (каретка, фокус) остаётся целым.
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.type == PointerEventType.Press) tapTick++
                    }
                }
            },
    )
}
