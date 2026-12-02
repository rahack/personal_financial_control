package ru.pfc.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import ru.pfc.app.ui.navigation.AppNavHost
import ru.pfc.app.ui.onboarding.DefaultIncomes
import ru.pfc.app.ui.onboarding.FirstRunGate
import ru.pfc.app.ui.onboarding.OnboardingScreen
import ru.pfc.app.ui.onboarding.OnboardingViewModel
import ru.pfc.app.ui.theme.AppTheme
import ru.pfc.app.ui.theme.isDarkTheme

/** Единственная Activity (KTD22): тема из настроек, первый запуск и навигация приложения. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val graph = (application as App).graph
        // Сохранённая тема известна до первого кадра: иначе он рисуется в системной теме и тут же перекрашивается.
        val storedTheme = graph.theme
        val hasAccounts = graph.hasAccounts
        val defaultIncomes = DefaultIncomes(advance = getString(R.string.income_advance), salary = getString(R.string.income_salary))
        setContent {
            val theme by storedTheme.collectAsStateWithLifecycle()
            val dark = isDarkTheme(theme)
            // Значки системных панелей следуют выбранной теме, а не только системной.
            DisposableEffect(dark) {
                val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
                onDispose {}
            }
            val scope = rememberCoroutineScope()
            AppTheme(theme) {
                FirstRunGate(
                    hasAccounts = hasAccounts,
                    onboarding = { done ->
                        val onboarding = viewModel {
                            OnboardingViewModel(createSavedStateHandle(), graph.clock, defaultIncomes, graph.firstRun::save)
                        }
                        OnboardingScreen(onboarding, onDone = done)
                    },
                ) {
                    AppNavHost(theme = theme, onThemeChange = { scope.launch { graph.themeSettings.set(it) } })
                }
            }
        }
    }
}
