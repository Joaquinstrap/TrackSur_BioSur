package com.example.tracksur_biosur.domain.usecase

import com.example.tracksur_biosur.domain.model.FieldReport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SummarizeReportsByRunUseCaseTest {

    private val useCase = SummarizeReportsByRunUseCase()

    private fun report(
        id: Int,
        run: String?,
        draft: Boolean = false,
        timestamp: Long = id.toLong()
    ) = FieldReport(
        id = id,
        categoria = "Categoria $id",
        descripcion = "Descripcion $id",
        timestamp = timestamp,
        operatorRun = run,
        isDraft = draft
    )

    @Test
    fun `ignora borradores y RUN vacios`() {
        val resultado = useCase.execute(
            listOf(
                report(1, "12345678-5"),
                report(2, "12345678-5", draft = true),
                report(3, null),
                report(4, "   ")
            )
        )

        assertEquals(1, resultado.size)
        assertEquals(1, resultado.first().reports.size)
    }

    @Test
    fun `agrupa el mismo RUN escrito con y sin formato`() {
        val resultado = useCase.execute(
            listOf(
                report(1, "12.345.678-5"),
                report(2, "123456785"),
                report(3, "11111111-1")
            )
        )

        assertEquals(2, resultado.size)

        val primero = resultado.first()
        assertEquals("123456785", primero.run)
        assertEquals("12.345.678-5", primero.displayRun)
        assertEquals(2, primero.reports.size)

        val segundo = resultado[1]
        assertEquals("111111111", segundo.run)
        assertEquals("11.111.111-1", segundo.displayRun)
    }

    @Test
    fun `ordena por cantidad de informes y luego por RUN`() {
        val resultado = useCase.execute(
            listOf(
                report(1, "11111111-1"),
                report(2, "22222222-2"),
                report(3, "22222222-2"),
                report(4, "22222222-2")
            )
        )

        assertEquals("222222222", resultado[0].run)
        assertEquals(3, resultado[0].reports.size)
        assertEquals("111111111", resultado[1].run)
    }

    @Test
    fun `ordena los informes de cada grupo del mas nuevo al mas antiguo`() {
        val resultado = useCase.execute(
            listOf(
                report(1, "12345678-5", timestamp = 100),
                report(2, "12345678-5", timestamp = 300),
                report(3, "12345678-5", timestamp = 200)
            )
        )

        val timestamps = resultado.first().reports.map { it.timestamp }
        assertEquals(listOf(300L, 200L, 100L), timestamps)
    }

    @Test
    fun `sin informes entregados devuelve lista vacia`() {
        assertTrue(useCase.execute(emptyList()).isEmpty())
        assertTrue(
            useCase.execute(listOf(report(1, "12345678-5", draft = true))).isEmpty()
        )
    }
}
