package ru.pfc.app.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import kotlinx.serialization.Serializable
import ru.pfc.app.R

// Типизированные маршруты Navigation Compose (KTD22).

@Serializable
data object HomeRoute

@Serializable
data object OperationsRoute

@Serializable
data object AnalysisRoute

@Serializable
data object ProfileRoute

/** Три вкладки нижней навигации (R34). */
enum class Tab(val route: Any, @StringRes val label: Int, @DrawableRes val icon: Int) {
    HOME(HomeRoute, R.string.tab_home, R.drawable.ic_home),
    OPERATIONS(OperationsRoute, R.string.tab_operations, R.drawable.ic_operations),
    ANALYSIS(AnalysisRoute, R.string.tab_analysis, R.drawable.ic_analysis),
}
