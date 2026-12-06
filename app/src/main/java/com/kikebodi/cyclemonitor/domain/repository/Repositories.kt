package com.kikebodi.cyclemonitor.domain.repository

import com.kikebodi.cyclemonitor.domain.model.Patient
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface PatientRepository {
    fun observePatients(): Flow<List<Patient>>
    fun observePatient(id: Long): Flow<Patient?>
    suspend fun addPatient(name: String): Long
    suspend fun renamePatient(id: Long, name: String)
    suspend fun deletePatient(id: Long)
}

interface PeriodDataRepository {
    suspend fun addPeriodStart(patientId: Long, date: LocalDate): Long
    suspend fun updatePeriodStart(id: Long, date: LocalDate)
    suspend fun deletePeriodStart(id: Long)
}
