package com.digitaltechdynamics.digiposmobile

import android.app.Application
import com.digitaltechdynamics.digiposmobile.data.AppDatabase
import com.digitaltechdynamics.digiposmobile.data.DigiPosRepository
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
