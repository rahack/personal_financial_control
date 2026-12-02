package ru.pfc.app

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.core.view.WindowCompat
import androidx.test.core.app.ActivityScenario
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import ru.pfc.app.ui.theme.ThemeSetting
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * Приложения для тестов Activity с подменённым признаком «есть счета»: база на встроенном SQLite
 * в Robolectric не открывается, а стартовый экран зависит только от этого признака.
 */
class AppWithAccounts : App() {
    override fun createGraph() = object : AppGraph(this@AppWithAccounts) {
        override val hasAccounts = flowOf(true)
    }
}

class AppWithoutAccounts : App() {
    override fun createGraph() = object : AppGraph(this@AppWithoutAccounts) {
        override val hasAccounts = flowOf(false)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(application = AppWithAccounts::class)
class MainActivityTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = RuntimeEnvironment.getApplication() as App

    private fun string(@StringRes id: Int) = app.getString(id)

    private fun storeTheme(theme: ThemeSetting) = runBlocking { app.graph.themeSettings.set(theme) }

    @After
    fun resetTheme() = storeTheme(ThemeSetting.SYSTEM)

    @Test
    fun storedThemeIsKnownBeforeFirstFrame() {
        storeTheme(ThemeSetting.DARK)
        assertEquals(ThemeSetting.DARK, AppGraph(app).theme.value)
    }

    @Test
    fun storedDarkThemeIsAppliedOnStart() {
        storeTheme(ThemeSetting.DARK)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val bars = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                assertFalse(bars.isAppearanceLightStatusBars, "Тёмная тема: значки строки состояния должны быть светлыми")
            }
        }
    }

    @Test
    fun withAccountsAppOpensHome() {
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithContentDescription(string(R.string.profile)).assertIsDisplayed()
        }
    }

    @Test
    @Config(application = AppWithoutAccounts::class)
    fun onboardingKeepsEnteredBalanceAfterRotation() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            compose.onNodeWithText(string(R.string.onboarding_start)).performClick()
            compose.onNode(hasText(string(R.string.account_cash)) and hasClickAction()).performScrollTo().performClick()
            compose.onNode(hasSetTextAction() and hasText(string(R.string.account_balance))).performTextInput("12345")

            scenario.recreate()

            compose.onNodeWithText(string(R.string.accounts_title)).assertIsDisplayed()
            compose.onNodeWithText("12345").assertIsDisplayed()
        }
    }
}
