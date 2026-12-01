package ru.pfc.app.ui.theme

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/** Выбор темы (R35). По умолчанию — как в системе (UX §7). */
enum class ThemeSetting { SYSTEM, LIGHT, DARK }

/** Хранит выбор темы в DataStore: он сохраняется после перезапуска и входит в системный бэкап вместе с настройками (KTD17). */
class ThemeSettings(private val store: DataStore<Preferences>) {
    val theme: Flow<ThemeSetting> = store.data
        // Нечитаемый файл настроек не должен ронять приложение: тогда тема как в системе.
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { preferences -> ThemeSetting.entries.find { it.name == preferences[THEME] } ?: ThemeSetting.SYSTEM }

    suspend fun set(theme: ThemeSetting) {
        store.edit { it[THEME] = theme.name }
    }

    private companion object {
        val THEME = stringPreferencesKey("theme")
    }
}
