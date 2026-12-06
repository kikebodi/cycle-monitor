package com.kikebodi.cyclemonitor.data.repository

import com.kikebodi.cyclemonitor.data.local.PatientDao
import com.kikebodi.cyclemonitor.data.local.PatientEntity
import com.kikebodi.cyclemonitor.data.local.PatientWithPeriods
import com.kikebodi.cyclemonitor.domain.model.Patient
import com.kikebodi.cyclemonitor.domain.model.PeriodStart
import com.kikebodi.cyclemonitor.domain.repository.PatientRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PatientRepositoryImpl(private val dao: PatientDao) : PatientRepository {

    override fun observePatients(): Flow<List<Patient>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observePatient(id: Long): Flow<Patient?> =
        dao.observe(id).map { it?.toDomain() }

    override suspend fun addPatient(name: String): Long =
        dao.insert(PatientEntity(name = name.trim()))

    override suspend fun renamePatient(id: Long, name: String) =
        dao.rename(id, name.trim())

    override suspend fun deletePatient(id: Long) = dao.delete(id)
}

private fun PatientWithPeriods.toDomain() = Patient(
    id = patient.id,
    name = patient.name,
    periodStarts = periodStarts
        .map { PeriodStart(id = it.id, patientId = it.patientId, startDate = it.startDate) }
        .sortedBy { it.startDate },
)
