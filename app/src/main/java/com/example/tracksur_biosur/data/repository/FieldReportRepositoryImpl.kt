package com.example.tracksur_biosur.data.repository

import com.example.tracksur_biosur.data.local.dao.FieldReportDao
import com.example.tracksur_biosur.data.local.entity.FieldReportEntity
import com.example.tracksur_biosur.domain.model.FieldReport
import com.example.tracksur_biosur.domain.repository.FieldReportRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FieldReportRepositoryImpl(
    private val dao: FieldReportDao
) : FieldReportRepository {

    override fun getAllReports(): Flow<List<FieldReport>> =
        dao.getAllReports().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getReportById(id: Int): FieldReport? =
        dao.getReportById(id)?.toDomain()

    override suspend fun saveReport(report: FieldReport): Long =
        if (report.id == 0) {
            dao.insertReport(report.toEntity())
        } else {
            dao.updateReport(report.toEntity())
            report.id.toLong()
        }

    override suspend fun updateReport(report: FieldReport) {
        dao.updateReport(report.toEntity())
    }

    override suspend fun deleteReport(report: FieldReport) {
        dao.deleteReport(report.toEntity())
    }

    private fun FieldReportEntity.toDomain() = FieldReport(
        id = id,
        categoria = categoria,
        descripcion = descripcion,
        timestamp = timestamp,
        photoPath = photoPath,
        extractedTextOcr = extractedTextOcr,
        operatorRun = operatorRun,
        equipos = equipos,
        isDraft = isDraft
    )

    private fun FieldReport.toEntity() = FieldReportEntity(
        id = id,
        categoria = categoria,
        descripcion = descripcion,
        timestamp = timestamp,
        photoPath = photoPath,
        extractedTextOcr = extractedTextOcr,
        operatorRun = operatorRun,
        equipos = equipos,
        isDraft = isDraft
    )
}
