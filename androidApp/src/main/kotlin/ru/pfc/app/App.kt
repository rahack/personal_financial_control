package ru.pfc.app

import android.app.Application

/** Точка входа процесса: создаёт граф зависимостей [AppGraph] (KTD5). */
open class App : Application() {
    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        graph = createGraph()
    }

    /** Тесты Activity подменяют граф: база на встроенном SQLite не открывается в Robolectric. */
    protected open fun createGraph(): AppGraph = AppGraph(this)
}
