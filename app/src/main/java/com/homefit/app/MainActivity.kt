package com.homefit.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import com.homefit.app.ui.HomeFitRoot
import com.homefit.app.ui.theme.HomeFitTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settings = (application as HomeFitApp).settingsRepository
        setContent {
            val themeId by settings.themeId.collectAsState(initial = com.homefit.app.ui.theme.Themes.DEFAULT_ID)
            val themeMode by settings.themeMode.collectAsState(initial = "system")
            // Режим оформления: система / всегда светлая / всегда тёмная —
            // без него светлые темы не видно в тёмном режиме системы.
            val darkTheme = when (themeMode) {
                "light" -> false
                "dark" -> true
                else -> isSystemInDarkTheme()
            }
            // enableEdgeToEdge() красит иконки баров по системной схеме. Когда
            // пользователь выбрал тему вручную, иконки должны следовать ей:
            // тёмная тема приложения на светлой системе оставляла тёмные иконки
            // на тёмном фоне (и наоборот).
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
            HomeFitTheme(themeId = themeId, darkTheme = darkTheme) {
                HomeFitRoot()
            }
        }
    }
}
