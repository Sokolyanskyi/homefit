package com.homefit.app.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.homefit.app.HomeFitApp
import com.homefit.app.ui.exercises.ExerciseLibraryScreen
import com.homefit.app.ui.history.HistoryScreen
import com.homefit.app.ui.history.WorkoutDetailScreen
import com.homefit.app.ui.motion.LocalMotionEnabled
import com.homefit.app.ui.motion.components.PillTab
import com.homefit.app.ui.motion.components.SpringPillNav
import com.homefit.app.ui.motion.rememberMotionEnabled
import com.homefit.app.ui.programs.ProgramEditorScreen
import com.homefit.app.ui.programs.ProgramsScreen
import com.homefit.app.ui.progress.ProgressScreen
import com.homefit.app.ui.session.SessionScreen
import com.homefit.app.ui.today.TodayScreen
import com.homefit.app.ui.weight.WeightScreen
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

object Routes {
    const val MAIN = "main"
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

/**
 * Корень приложения. Верхнеуровневые вкладки живут в горизонтальном пейджере
 * (свайп пальцем), детальные экраны — в NavHost поверх него.
 */
@Composable
fun HomeFitRoot() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val motionOn = rememberMotionEnabled()
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { tabs.size })

    // Переход на вкладку: соседнюю страницу докручиваем пружиной, далёкую
    // (тап по другому краю бара) ставим сразу — пролёт через все страницы
    // выглядит мельтешением и стоит кадров.
    val selectTab: (String) -> Unit = { route ->
        val index = tabs.indexOfFirst { it.route == route }
        if (index >= 0 && index != pagerState.currentPage) {
            scope.launch {
                if ((index - pagerState.currentPage).absoluteValue == 1) {
                    pagerState.animateScrollToPage(
                        index,
                        animationSpec = if (motionOn)
                            spring(dampingRatio = 0.85f, stiffness = 320f)
                        else snap(),
                    )
                } else {
                    pagerState.scrollToPage(index)
                }
            }
        }
    }

    // Как и старый стек навигации: назад с любой вкладки возвращает на Главную.
    BackHandler(enabled = currentRoute == Routes.MAIN && pagerState.currentPage != 0) {
        scope.launch {
            pagerState.animateScrollToPage(
                0,
                animationSpec = if (motionOn)
                    spring(dampingRatio = 0.85f, stiffness = 320f)
                else snap(),
            )
        }
    }

    // FAB в навбаре: продолжает активную тренировку или стартует свободную.
    val app = LocalContext.current.applicationContext as HomeFitApp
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
                if (currentRoute == Routes.MAIN) {
                    // На широких экранах бар не растягивается на всю планшетную ширину.
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        SpringPillNav(
                            tabs = tabs.map { PillTab(it.route, it.label, it.icon) },
                            selectedRoute = tabs[pagerState.currentPage].route,
                            onSelect = { tab -> selectTab(tab.route) },
                            centerIcon = Icons.Outlined.PlayArrow,
                            centerContentDescription = "Начать тренировку",
                            onCenterClick = startWorkout,
                            modifier = Modifier.widthIn(max = 560.dp),
                        )
                    }
                }
            },
        ) { padding ->
            // Спецификации переходов фиксируем снаружи: внутри лямбд переходов
            // вызывать @Composable нельзя, а флаг анимаций нужен всегда.
            val fade = if (motionOn) tween<Float>(200) else snap()
            val rise = if (motionOn) spring<IntOffset>(dampingRatio = 0.8f, stiffness = 500f)
            else snap<IntOffset>()

            // Верхний inset применяем здесь; экраны внутри не добавляют его
            // повторно. Ширина ограничена читаемой: каталог и библиотека
            // используют широкий максимум, остальное читается колонкой ~600dp.
            val wideHost = currentRoute == Routes.MAIN ||
                currentRoute?.startsWith("exercises") == true
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(top = padding.calculateTopPadding()),
                contentAlignment = Alignment.TopCenter,
            ) {
                NavHost(
                    navController = navController,
                    startDestination = Routes.MAIN,
                    // Нижний отступ Scaffold не применяем: контент заходит под
                    // плавающий бар, экраны сами добавляют клиренс.
                    modifier = Modifier
                        .widthIn(max = if (wideHost) 840.dp else 600.dp)
                        .fillMaxSize(),
                    enterTransition = {
                        slideInVertically(rise) { it / 3 } + fadeIn(fade)
                    },
                    exitTransition = { fadeOut(fade) },
                    popEnterTransition = { fadeIn(fade) },
                    popExitTransition = {
                        slideOutVertically(rise) { it / 3 } + fadeOut(fade)
                    },
                ) {
                    composable(Routes.MAIN) {
                        MainTabs(
                            pagerState = pagerState,
                            motionOn = motionOn,
                            navController = navController,
                            onOpenTab = selectTab,
                        )
                    }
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

/**
 * Пять верхнеуровневых экранов в свайпаемом пейджере. Смена страницы
 * синхронизирована с пилюлей навбара, а уходящая страница мягко гаснет.
 */
@Composable
private fun MainTabs(
    pagerState: PagerState,
    motionOn: Boolean,
    navController: NavController,
    onOpenTab: (String) -> Unit,
) {
    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
        key = { tabs[it].route },
        flingBehavior = PagerDefaults.flingBehavior(
            state = pagerState,
            // Один свайп — одна вкладка: без перескока через страницу.
            pagerSnapDistance = PagerSnapDistance.atMost(1),
        ),
    ) { page ->
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (motionOn) {
                        // Лёгкая глубина: уходящая страница чуть гаснет,
                        // приходящая проявляется. Читается в слое, без рекомпозиции.
                        val distance = (
                            (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                        ).absoluteValue.coerceIn(0f, 1f)
                        alpha = 1f - 0.12f * distance
                    }
                },
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                Modifier
                    .widthIn(max = if (tabs[page].route == Routes.PROGRAMS) 840.dp else 600.dp)
                    .fillMaxSize(),
            ) {
                when (tabs[page].route) {
                    Routes.TODAY -> TodayScreen(navController, onOpenTab)
                    Routes.WEIGHT -> WeightScreen()
                    Routes.PROGRAMS -> ProgramsScreen(navController)
                    Routes.HISTORY -> HistoryScreen(navController)
                    Routes.PROGRESS -> ProgressScreen()
                }
            }
        }
    }
}
