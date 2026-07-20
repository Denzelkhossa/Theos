package com.theoslms.app

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.theoslms.app.data.local.TheosDatabase
import com.theoslms.app.data.preferences.SessionStore
import com.theoslms.app.data.remote.RemoteApiClient
import com.theoslms.app.data.repository.CloudRepository
import com.theoslms.app.workers.OfflineSyncWorker
import androidx.work.Constraints
import androidx.work.NetworkType
import com.theoslms.app.data.repository.TheosRepository
import com.theoslms.app.workers.StudyReminderWorker
import java.util.concurrent.TimeUnit

class TheosApplication : Application() {
    lateinit var database: TheosDatabase
        private set
    lateinit var sessionStore: SessionStore
        private set
    lateinit var remoteApi: RemoteApiClient
        private set
    lateinit var cloudRepository: CloudRepository
        private set
    lateinit var repository: TheosRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = TheosDatabase.get(this)
        sessionStore = SessionStore(this)
        remoteApi = RemoteApiClient(sessionStore)
        cloudRepository = CloudRepository(remoteApi, sessionStore, database.dao())
        repository = TheosRepository(database.dao(), sessionStore, cloudRepository)
        scheduleStudyReminder()
        scheduleOfflineSync()
    }

    private fun scheduleOfflineSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<OfflineSyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "theos-offline-sync",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    private fun scheduleStudyReminder() {
        val request = PeriodicWorkRequestBuilder<StudyReminderWorker>(24, TimeUnit.HOURS).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "daily-study-reminder",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
