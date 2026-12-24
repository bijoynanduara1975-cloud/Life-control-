package com.example

import android.app.Application
import com.example.data.local.LifeControlDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.local.seedInitialData
import com.example.data.repository.LifeControlRepository
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class LifeControlApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: LifeControlDatabase
        private set
    lateinit var repository: LifeControlRepository
        private set
    lateinit var preferencesRepository: PreferencesRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = LifeControlDatabase.getInstance(this)
        repository = LifeControlRepository(this, database)
        preferencesRepository = PreferencesRepository(this)
        ReminderScheduler.ensureChannel(this)

        appScope.launch {
            seedInitialData(database)
            repository.evaluateComebackStatus()
            val prefs = preferencesRepository.preferences.first()
            ReminderScheduler.syncReminders(this@LifeControlApp, prefs)
        }
    }
}
