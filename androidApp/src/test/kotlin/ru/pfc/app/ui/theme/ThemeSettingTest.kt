package ru.pfc.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import ru.pfc.app.R
import ru.pfc.app.ui.profile.ProfileScreen
import java.io.File
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class ThemeSettingTest {
    @get:Rule
    val compose = createComposeRule()

    @get:Rule
    val folder = TemporaryFolder()

    /** Новый экземпляр DataStore на том же файле — как после перезапуска приложения. */
    private fun <T> withSettings(block: suspend (ThemeSettings) -> T): T = runBlocking {
        val job = Job()
        try {
            val store = PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + job)) {
                File(folder.root, "settings.preferences_pb")
            }
            block(ThemeSettings(store))
        } finally {
            job.cancel()
            job.join()
        }
    }

    @Test
    fun themeFollowsSystemByDefault() {
        assertEquals(ThemeSetting.SYSTEM, withSettings { it.theme.first() })
    }

    @Test
    fun chosenDarkThemeSurvivesRestart() {
        withSettings { it.set(ThemeSetting.DARK) }
        assertEquals(ThemeSetting.DARK, withSettings { it.theme.first() })
    }

    @Test
    fun unreadableSettingsFileFallsBackToSystem() {
        File(folder.root, "settings.preferences_pb").writeBytes(byteArrayOf(-1, -1, -1))
        assertEquals(ThemeSetting.SYSTEM, withSettings { it.theme.first() })
    }

    @Test
    fun darkAndLightSettingsApplyTheirColors() {
        var dark = Color.Unspecified
        var light = Color.Unspecified
        compose.setContent {
            AppTheme(ThemeSetting.DARK) { dark = MaterialTheme.colorScheme.background }
            AppTheme(ThemeSetting.LIGHT) { light = MaterialTheme.colorScheme.background }
        }
        compose.waitForIdle()
        assertEquals(DarkColors.background, dark)
        assertEquals(LightColors.background, light)
    }

    @Test
    fun choosingDarkThemeInProfileReportsIt() {
        var chosen: ThemeSetting? = null
        compose.setContent {
            AppTheme(ThemeSetting.LIGHT) { ProfileScreen(theme = ThemeSetting.LIGHT, onThemeChange = { chosen = it }, onBack = {}) }
        }
        compose.onNodeWithText(RuntimeEnvironment.getApplication().getString(R.string.theme_dark)).performClick()
        assertEquals(ThemeSetting.DARK, chosen)
    }
}
