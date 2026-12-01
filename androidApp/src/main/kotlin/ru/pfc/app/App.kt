package ru.pfc.app

import android.app.Application

/** Точка входа процесса: создаёт граф зависимостей [AppGraph] (KTD5). */
class App : Application() {
    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        graph = AppGraph(this)
    }
}
