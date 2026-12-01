package ru.pfc.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import ru.pfc.app.R
import ru.pfc.app.ui.theme.AppTheme
import ru.pfc.app.ui.theme.ThemeSetting
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class NavigationTest {
    @get:Rule
    val compose = createComposeRule()

    private fun string(@StringRes id: Int) = RuntimeEnvironment.getApplication().getString(id)

    private fun show(content: @Composable () -> Unit) = compose.setContent { AppTheme(ThemeSetting.DARK, content) }

    private fun showApp() = show { AppNavHost(theme = ThemeSetting.DARK, onThemeChange = {}) }

    private fun selectTab(tab: Tab) = compose.onNode(hasText(string(tab.label)) and isSelectable()).performClick()

    private fun plus() = compose.onNodeWithContentDescription(string(R.string.add_operation))

    @Test
    fun switchingTabsKeepsScrollPositionOfEachTab() {
        show {
            AppShell(
                tabContent = { tab, _ -> LazyColumn(Modifier.testTag("list")) { items(100) { Text("${tab.name} $it") } } },
                profileContent = {},
            )
        }
        selectTab(Tab.OPERATIONS)
        compose.onNodeWithTag("list").performScrollToIndex(60)
        compose.onNodeWithText("OPERATIONS 60").assertIsDisplayed()

        selectTab(Tab.HOME)
        compose.onNodeWithText("HOME 0").assertIsDisplayed()

        selectTab(Tab.OPERATIONS)
        compose.onNodeWithText("OPERATIONS 60").assertIsDisplayed()
    }

    @Test
    fun plusOpensInputSheetFromEveryTab() {
        showApp()
        Tab.entries.forEach { tab ->
            selectTab(tab)
            plus().performClick()
            compose.onNodeWithText(string(R.string.input_title)).assertIsDisplayed()
            compose.onNodeWithContentDescription(string(R.string.close)).performClick()
            compose.onNodeWithText(string(R.string.input_title)).assertDoesNotExist()
        }
    }

    @Test
    fun longPressOnPlusOpensManualInputBeforeVoiceExists() {
        showApp()
        plus().performTouchInput { longClick() }
        compose.onNodeWithText(string(R.string.input_title)).assertIsDisplayed()
    }

    @Test
    fun profileIconOnHomeOpensProfileAndBackReturns() {
        showApp()
        compose.onNodeWithContentDescription(string(R.string.profile)).performClick()
        compose.onNodeWithText(string(R.string.appearance)).assertIsDisplayed()
        plus().assertDoesNotExist()

        compose.onNodeWithContentDescription(string(R.string.back)).performClick()
        compose.onNodeWithContentDescription(string(R.string.profile)).assertIsDisplayed()
    }

    @Test
    fun secondBackTapDuringTransitionKeepsHome() {
        showApp()
        compose.onNodeWithContentDescription(string(R.string.profile)).performClick()
        compose.waitForIdle()

        compose.mainClock.autoAdvance = false
        val back = compose.onNodeWithContentDescription(string(R.string.back))
        back.performClick()
        back.performClick()
        compose.mainClock.autoAdvance = true

        compose.onNodeWithContentDescription(string(R.string.profile)).assertIsDisplayed()
    }

    @Test
    fun secondProfileTapDuringTransitionOpensProfileOnce() {
        showApp()
        compose.mainClock.autoAdvance = false
        val profile = compose.onNodeWithContentDescription(string(R.string.profile))
        profile.performClick()
        profile.performClick()
        compose.mainClock.autoAdvance = true

        compose.onNodeWithContentDescription(string(R.string.back)).performClick()
        compose.onNodeWithContentDescription(string(R.string.profile)).assertIsDisplayed()
    }

    @Test
    fun everyClickableElementHasTextOrDescriptionForScreenReader() {
        showApp()
        assertClickablesAreLabelled()
        compose.onNodeWithContentDescription(string(R.string.profile)).performClick()
        assertClickablesAreLabelled()
    }

    private fun assertClickablesAreLabelled() {
        val nodes = compose.onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertTrue(nodes.isNotEmpty())
        nodes.forEach { node ->
            val labelled = SemanticsProperties.ContentDescription in node.config || SemanticsProperties.Text in node.config
            assertTrue(labelled, "Без подписи для диктора: ${node.config}")
        }
    }
}
