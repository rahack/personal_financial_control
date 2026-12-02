package ru.pfc.app

import android.content.Context
import android.util.Log
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.runBlocking
import ru.pfc.app.ui.theme.ThemeSetting
import ru.pfc.app.ui.theme.ThemeSettings
import ru.pfc.shared.data.AppDatabase
import ru.pfc.shared.data.buildAppDatabase
import ru.pfc.shared.data.databaseBuilder
import ru.pfc.shared.data.repository.AccountRepository
import ru.pfc.shared.data.repository.CategoryRepository
import ru.pfc.shared.data.repository.FirstRunRepository
import ru.pfc.shared.data.repository.OperationRepository
import ru.pfc.shared.data.repository.PlanningRepository
import ru.pfc.shared.data.repository.SkippedRowLogger
import ru.pfc.shared.time.AppClock
import ru.pfc.shared.time.SystemAppClock

/** Повреждённый файл настроек заменяется пустым: выбор темы сбрасывается, а приложение продолжает работать. */
private val Context.settingsStore by preferencesDataStore(
    name = "settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Зависимости приложения, собранные вручную (KTD5). Экраны, служба уведомлений и фоновые задачи берут отсюда
 * одни и те же экземпляры. База открывается при первом обращении.
 */
open class AppGraph(context: Context) {
    private val appContext = context.applicationContext

    val clock: AppClock = SystemAppClock

    /** Пропущенная при чтении строка базы попадает в журнал без сумм и текстов (T6, U3 шаг 7). */
    private val skippedRowLogger = SkippedRowLogger { table, id, rule -> Log.w(LOG_TAG, "Пропущена строка $table/$id: $rule") }

    val database: AppDatabase by lazy { databaseBuilder(appContext).buildAppDatabase(clock) }
    val accounts by lazy { AccountRepository(database, skippedRowLogger) }
    val operations by lazy { OperationRepository(database, skippedRowLogger) }
    val categories by lazy { CategoryRepository(database, skippedRowLogger) }
    val planning by lazy { PlanningRepository(database, skippedRowLogger) }
    val firstRun by lazy { FirstRunRepository(database) }

    /** Есть ли счета: без них приложение открывается первым запуском (U6). */
    open val hasAccounts: Flow<Boolean> get() = accounts.observeAccounts().map { it.isNotEmpty() }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val themeSettings = ThemeSettings(appContext.settingsStore)

    /**
     * Выбранная тема на весь процесс. Первое значение читается из файла сразу при первом обращении, поэтому
     * первый кадр и Activity, пересозданная после поворота, рисуются в сохранённой теме, а не в системной.
     */
    val theme: StateFlow<ThemeSetting> by lazy {
        themeSettings.theme.stateIn(appScope, SharingStarted.Eagerly, runBlocking { themeSettings.theme.first() })
    }

    private companion object {
        const val LOG_TAG = "pfc"
    }
}
