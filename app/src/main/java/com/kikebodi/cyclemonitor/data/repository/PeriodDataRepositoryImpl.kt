package com.kikebodi.cyclemonitor.data.repository

import com.kikebodi.cyclemonitor.data.local.PeriodStartDao
import com.kikebodi.cyclemonitor.data.local.PeriodStartEntity
import com.kikebodi.cyclemonitor.domain.repository.PeriodDataRepository
import java.time.LocalDate

class PeriodDataRepositoryImpl(private val dao: PeriodStartDao) : PeriodDataRepository {

    override suspend fun addPeriodStart(patientId: Long, date: LocalDate): Long =
        dao.insert(PeriodStartEntity(patientId = patientId, startDate = date))

    override suspend fun updatePeriodStart(id: Long, date: LocalDate) =
        dao.updateDate(id, date)

    override suspend fun deletePeriodStart(id: Long) = dao.delete(id)
}
