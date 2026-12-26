package com.example

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.remote.CloudSyncRepository
import com.example.data.remote.GeminiCoachService
import com.example.data.repository.FloorGainRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }
    val repository: FloorGainRepository by lazy { FloorGainRepository(database) }
    val cloudSyncRepository: CloudSyncRepository by lazy { CloudSyncRepository(appContext) }
    val geminiCoachService: GeminiCoachService by lazy { GeminiCoachService() }
}
