package com.example.tracksur_biosur.domain.usecase

import com.example.tracksur_biosur.domain.model.FieldReport
import com.example.tracksur_biosur.util.RunFormatter

data class RunReportGroup(
    val run: String,
    val displayRun: String,
    val reports: List<FieldReport>
)

/**
 * Agrupa los informes entregados por RUN para el "Reporte de empleados".
 *
 * Solo considera informes firmados (no borradores) y con RUN no vacio.
 * El resultado queda ordenado por cantidad de informes y luego por RUN.
 */
class SummarizeReportsByRunUseCase {

    fun execute(reports: List<FieldReport>): List<RunReportGroup> =
        reports.asSequence()
            .filter { !it.isDraft }
            .filter { RunFormatter.normalize(it.operatorRun).isNotEmpty() }
            .groupBy { RunFormatter.normalize(it.operatorRun) }
            .map { (run, runReports) ->
                RunReportGroup(
                    run = run,
                    displayRun = RunFormatter.format(run),
                    reports = runReports.sortedByDescending { it.timestamp }
                )
            }
            .sortedWith(
                compareByDescending<RunReportGroup> { it.reports.size }
                    .thenBy { it.run }
            )
}
