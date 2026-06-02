package com.example

import android.app.Application
import com.example.data.AppDatabase
import com.example.data.DigiPosRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

class DigiPosApplication : Application() {
    private val applicationScope = CoroutineScope(SupervisorJob())

    val database by lazy { AppDatabase.getDatabase(this, applicationScope) }
    val repository by lazy { DigiPosRepository(database) }

    override fun onCreate() {
        super.onCreate()
    }
}
