package com.example.tracksur_biosur.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidateRunUseCaseTest {

    private val useCase = ValidateRunUseCase()

    @Test
    fun `acepta RUN validos con y sin formato`() {
        val validos = listOf(
            "12345678-5",
            "12.345.678-5",
            "123456785",
            "11111111-1",
            "20000003-K"
        )

        for (run in validos) {
            assertTrue("deberia aceptar $run", useCase.execute(run) is ValidateRunUseCase.Result.Success)
        }
    }

    @Test
    fun `rechaza RUN vacio o demasiado corto`() {
        assertTrue(useCase.execute("") is ValidateRunUseCase.Result.Error)
        assertTrue(useCase.execute("   ") is ValidateRunUseCase.Result.Error)
        assertTrue(useCase.execute("123") is ValidateRunUseCase.Result.Error)
    }

    @Test
    fun `rechaza digito verificador incorrecto`() {
        val resultado = useCase.execute("12345678-4")

        assertTrue(resultado is ValidateRunUseCase.Result.Error)
        assertEquals(
            "El digito verificador del Run no es valido",
            (resultado as ValidateRunUseCase.Result.Error).message
        )
    }

    @Test
    fun `rechaza cuerpo con letras`() {
        val resultado = useCase.execute("abcdefgh-5")

        assertTrue(resultado is ValidateRunUseCase.Result.Error)
        assertEquals(
            "El cuerpo del Run no debe contener letras",
            (resultado as ValidateRunUseCase.Result.Error).message
        )
    }
}
