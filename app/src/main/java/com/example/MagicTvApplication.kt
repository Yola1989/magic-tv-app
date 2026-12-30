package com.example

import android.app.Application
import com.example.data.local.MagicTvDatabase
import com.example.data.preferences.AppPreferences
import com.example.data.remote.NetworkClientFactory
import com.example.data.remote.RemoteConfigRepository
import com.example.data.repository.IptvRepository
import com.example.data.repository.VodRepository

class AppContainer(application: Application) {
    val preferences: AppPreferences by lazy { AppPreferences(application) }
    val database: MagicTvDatabase by lazy { MagicTvDatabase.getInstance(application) }
    private val okHttpClient by lazy { NetworkClientFactory.createOkHttpClient() }
    val remoteConfigRepository: RemoteConfigRepository by lazy {
        RemoteConfigRepository(okHttpClient, preferences)
    }
    private val xtreamApiService by lazy { NetworkClientFactory.createXtreamApiService(okHttpClient) }
    val iptvRepository: IptvRepository by lazy { IptvRepository(database, xtreamApiService) }
    val vodRepository: VodRepository by lazy { VodRepository(database, xtreamApiService) }
}

class MagicTvApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
