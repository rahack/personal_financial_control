package ru.pfc.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ru.pfc.app.R
import ru.pfc.app.ui.components.BottomBar
import ru.pfc.app.ui.components.HeaderAction
import ru.pfc.app.ui.components.ScreenHeader
import ru.pfc.app.ui.profile.ProfileScreen
import ru.pfc.app.ui.theme.ThemeSetting

/** Навигация приложения: вкладки, профиль и лист ввода операции. */
@Composable
fun AppNavHost(theme: ThemeSetting, onThemeChange: (ThemeSetting) -> Unit) {
    AppShell(
        tabContent = { tab, openProfile -> TabScreen(tab, openProfile) },
        profileContent = { back -> ProfileScreen(theme, onThemeChange, back) },
    )
}

/**
 * Оболочка (R34): экраны вкладок и профиля, плавающая нижняя навигация поверх вкладок и лист ввода операции.
 * Вкладка при переключении сохраняет своё состояние, в том числе прокрутку.
 */
@Composable
fun AppShell(
    tabContent: @Composable (tab: Tab, openProfile: () -> Unit) -> Unit,
    profileContent: @Composable (back: () -> Unit) -> Unit,
    navController: NavHostController = rememberNavController(),
) {
    var inputOpen by rememberSaveable { mutableStateOf(false) }
    val destination = navController.currentBackStackEntryAsState().value?.destination
    val currentTab = Tab.entries.find { tab -> destination?.hasRoute(tab.route::class) == true }
    val openProfile = { navController.navigate(ProfileRoute) }
    // Граф навигации строится один раз: экраны берутся через актуальные ссылки, а не пересоздают граф при смене темы.
    val tabScreen by rememberUpdatedState(tabContent)
    val profileScreen by rememberUpdatedState(profileContent)
    // Переходы срабатывают только с экрана, который уже открыт полностью: повторное нажатие во время анимации
    // не открывает профиль дважды и не снимает со стека главную.

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        NavHost(navController, startDestination = HomeRoute, modifier = Modifier.fillMaxSize()) {
            composable<HomeRoute> { tabScreen(Tab.HOME, dropUnlessResumed(block = openProfile)) }
            composable<OperationsRoute> { tabScreen(Tab.OPERATIONS, dropUnlessResumed(block = openProfile)) }
            composable<AnalysisRoute> { tabScreen(Tab.ANALYSIS, dropUnlessResumed(block = openProfile)) }
            composable<ProfileRoute> { profileScreen(dropUnlessResumed { navController.popBackStack() }) }
        }
        if (currentTab != null) {
            BottomBar(
                current = currentTab,
                onSelect = { tab -> navController.selectTab(tab) },
                onAdd = { inputOpen = true },
                onAddLongPress = { inputOpen = true },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(16.dp),
            )
        }
    }
    if (inputOpen) OperationInputSheet(onClose = { inputOpen = false })
}

private fun NavHostController.selectTab(tab: Tab) {
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** Лист ввода операции (KTD22). Поля ввода добавляет U7. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OperationInputSheet(onClose: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onClose, containerColor = MaterialTheme.colorScheme.surface) {
        ScreenHeader(
            title = stringResource(R.string.input_title),
            action = HeaderAction(R.drawable.ic_close, stringResource(R.string.close), onClose),
        )
    }
}

/** Экран вкладки: заголовок, а на главной ещё и значок профиля (UX 2). Содержимое вкладок добавляют U8, U9 и U20. */
@Composable
private fun TabScreen(tab: Tab, openProfile: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        ScreenHeader(
            title = stringResource(tab.label),
            action = if (tab == Tab.HOME) HeaderAction(R.drawable.ic_profile, stringResource(R.string.profile), openProfile) else null,
        )
    }
}
