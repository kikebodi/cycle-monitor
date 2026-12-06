package com.kikebodi.cyclemonitor

import android.app.Application
import android.content.Context
import com.kikebodi.cyclemonitor.data.local.CycleDatabase
import com.kikebodi.cyclemonitor.data.repository.PatientRepositoryImpl
import com.kikebodi.cyclemonitor.data.repository.PeriodDataRepositoryImpl
import com.kikebodi.cyclemonitor.domain.cycle.TodayProvider
import com.kikebodi.cyclemonitor.domain.repository.PatientRepository
import com.kikebodi.cyclemonitor.domain.repository.PeriodDataRepository

class CycleMonitorApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Manual dependency wiring: small enough that a DI framework is not worth it. */
class AppContainer(context: Context) {
    private val database = CycleDatabase.create(context)
    val patientRepository: PatientRepository = PatientRepositoryImpl(database.patientDao())
    val periodDataRepository: PeriodDataRepository = PeriodDataRepositoryImpl(database.periodStartDao())
    val todayProvider = TodayProvider()
}
