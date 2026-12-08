package com.homefit.app.ui

import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.homefit.app.HomeFitApp
import com.homefit.app.ui.exercises.ExerciseLibraryScreen
import kotlinx.coroutines.launch
import com.homefit.app.ui.history.HistoryScreen
import com.homefit.app.ui.history.WorkoutDetailScreen
import com.homefit.app.ui.motion.LocalMotionEnabled
import com.homefit.app.ui.motion.components.PillTab
import com.homefit.app.ui.motion.components.SpringPillNav
import com.homefit.app.ui.motion.rememberMotionEnabled
import com.homefit.app.ui.progress.ProgressScreen
import com.homefit.app.ui.programs.ProgramEditorScreen
import com.homefit.app.ui.programs.ProgramsScreen
import com.homefit.app.ui.session.SessionScreen
import com.homefit.app.ui.today.TodayScreen
import com.homefit.app.ui.weight.WeightScreen

object Routes {
    const val TODAY = "today"
    const val WEIGHT = "weight"
    const val PROGRAMS = "programs"
    const val HISTORY = "history"
    const val PROGRESS = "progress"
    const val EXERCISES = "exercises?group={group}&q={q}"
    const val SESSION = "session/{workoutId}"
    const val PROGRAM_EDITOR = "program/{programId}"
    const val WORKOUT_DETAIL = "workout/{workoutId}"

    fun session(workoutId: Long) = "session/$workoutId"
    fun programEditor(programId: Long) = "program/$programId"
    fun workoutDetail(workoutId: Long) = "workout/$workoutId"
    fun exercises(group: String? = null, query: String? = null): String {
        val parts = mutableListOf<String>()
        if (!group.isNullOrBlank()) parts += "group=${android.net.Uri.encode(group)}"
        if (!query.isNullOrBlank()) parts += "q=${android.net.Uri.encode(query)}"
        return if (parts.isEmpty()) "exercises" else "exercises?" + parts.joinToString("&")
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.TODAY, "Главная", Icons.Outlined.Home),
    Tab(Routes.WEIGHT, "Вес", Icons.Outlined.MonitorWeight),
    Tab(Routes.PROGRAMS, "Каталог", Icons.Outlined.FitnessCenter),
    Tab(Routes.HISTORY, "История", Icons.Outlined.History),
    Tab(Routes.PROGRESS, "Прогресс", Icons.Outlined.Insights),
)

/** Детальные экраны въезжают снизу; табы сменяются мягким каскадом страниц. */
private val detailRoutes = setOf(Routes.SESSION, Routes.PROGRAM_EDITOR, Routes.WORKOUT_DETAIL)

@Composable
fun HomeFitRoot() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val topLevel = setOf(Routes.TODAY, Routes.WEIGHT, Routes.PROGRAMS, Routes.HISTORY, Routes.PROGRESS)
    val motionOn = rememberMotionEnabled()

    // FAB в навбаре: продолжает активную тренировку или стартует свободную.
    val app = LocalContext.current.applicationContext as HomeFitApp
    val scope = rememberCoroutineScope()
    val startWorkout: () -> Unit = {
        scope.launch {
            val active = app.workoutRepository.getActiveWorkout()
            val id = active?.id ?: app.workoutRepository.startWorkout("Свободная тренировка", null)
            navController.navigate(Routes.session(id))
        }
    }

    CompositionLocalProvider(LocalMotionEnabled provides motionOn) {
        // imePadding: при edge-to-edge окно не ресайзится под клавиатуру,
        // поэтому поднимаем всё приложение на высоту IME.
        Scaffold(
            modifier = Modifier.imePadding(),
            bottomBar = {
                if (currentRoute in topLevel) {
                    // На широких экранах бар не растягивается на всю планшетную ширину.
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    SpringPillNav(
                        tabs = tabs.map { PillTab(it.route, it.label, it.icon) },
                        selectedRoute = currentRoute,
                        onSelect = { tab ->
                            if (currentRoute != tab.route) {
                                if (tab.route == Routes.TODAY) {
                                    // Стартовый таб: пересобираем стек с нуля —
                                    // иначе saveState/restoreState может вернуть чужой таб.
                                    navController.navigate(Routes.TODAY) {
                                        popUpTo(Routes.TODAY) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                } else {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            }
                        },
                        centerIcon = Icons.Outlined.PlayArrow,
                        centerContentDescription = "Начать тренировку",
                        onCenterClick = startWorkout,
                        modifier = Modifier.widthIn(max = 560.dp),
                    )
                    }
                }
            }
        ) { padding ->
            // Спецификации переходов фиксируем снаружи: внутри лямбд переходов
            // вызывать @Composable нельзя, а флаг анимаций нужен всегда.
            val fade = if (motionOn) tween<Float>(200) else snap()
            val slide = if (motionOn) tween<IntOffset>(200) else snap<IntOffset>()
            val rise = if (motionOn) spring<IntOffset>(dampingRatio = 0.8f, stiffness = 500f)
            else snap<IntOffset>()

            // Верхний inset применяем здесь; экраны внутри не добавляют его
            // повторно. Контент ограничен читаемой шириной и центрируется:
            // каталог и библиотека используют широкий максимум, остальные
            // экраны читаются одной колонкой ~600dp.
            val wideContent = currentRoute?.startsWith("exercises") == true ||
                currentRoute == Routes.PROGRAMS
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(top = padding.calculateTopPadding()),
                contentAlignment = Alignment.TopCenter,
            ) {
            NavHost(
                navController = navController,
                startDestination = Routes.TODAY,
                // Нижний отступ Scaffold не применяем: контент заходит под
                // плавающий бар (для прозрачного выреза под FAB), а экраны
                // сами добавляют клиренс через Fit.navBarClearance.
                modifier = Modifier
                    .widthIn(max = if (wideContent) 840.dp else 600.dp)
                    .fillMaxSize(),
                enterTransition = {
                    if (targetState.destination.route in detailRoutes) {
                        slideInVertically(rise) { it / 3 } + fadeIn(fade)
                    } else {
                        fadeIn(fade) + slideInVertically(rise) { it / 16 }
                    }
                },
                exitTransition = {
                    if (targetState.destination.route in detailRoutes) {
                        fadeOut(fade)
                    } else {
                        fadeOut(fade) + slideOutVertically(slide) { -it / 14 }
                    }
                },
                popEnterTransition = {
                    if (initialState.destination.route in detailRoutes) {
                        fadeIn(fade)
                    } else {
                        fadeIn(fade) + slideInVertically(slide) { -it / 14 }
                    }
                },
                popExitTransition = {
                    if (initialState.destination.route in detailRoutes) {
                        slideOutVertically(rise) { it / 3 } + fadeOut(fade)
                    } else {
                        fadeOut(fade) + slideOutVertically(slide) { it / 14 }
                    }
                },
            ) {
                composable(Routes.TODAY) { TodayScreen(navController) }
                composable(Routes.WEIGHT) { WeightScreen() }
                composable(Routes.PROGRAMS) { ProgramsScreen(navController) }
                composable(Routes.HISTORY) { HistoryScreen(navController) }
                composable(Routes.PROGRESS) { ProgressScreen() }
                composable(
                    route = Routes.EXERCISES,
                    arguments = listOf(
                        navArgument("group") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument("q") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
                ) { entry ->
                    ExerciseLibraryScreen(
                        initialGroup = entry.arguments?.getString("group"),
                        initialQuery = entry.arguments?.getString("q"),
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(
                    route = Routes.SESSION,
                    arguments = listOf(navArgument("workoutId") { type = NavType.LongType }),
                ) { entry ->
                    val workoutId = requireNotNull(entry.arguments?.getLong("workoutId"))
                    SessionScreen(navController = navController, workoutId = workoutId)
                }
                composable(
                    route = Routes.PROGRAM_EDITOR,
                    arguments = listOf(navArgument("programId") { type = NavType.LongType }),
                ) { entry ->
                    val programId = requireNotNull(entry.arguments?.getLong("programId"))
                    ProgramEditorScreen(navController = navController, programId = programId)
                }
                composable(
                    route = Routes.WORKOUT_DETAIL,
                    arguments = listOf(navArgument("workoutId") { type = NavType.LongType }),
                ) { entry ->
                    val workoutId = requireNotNull(entry.arguments?.getLong("workoutId"))
                    WorkoutDetailScreen(navController = navController, workoutId = workoutId)
                }
            }
            }
        }
    }
}
