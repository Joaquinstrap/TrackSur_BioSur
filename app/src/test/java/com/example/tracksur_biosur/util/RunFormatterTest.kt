package com.example.tracksur_biosur.util

import org.junit.Assert.assertEquals
import org.junit.Test

class RunFormatterTest {

    @Test
    fun `normaliza quitando puntos, guiones y espacios`() {
        assertEquals("123456785", RunFormatter.normalize(" 12.345.678-5 "))
        assertEquals("12345678K", RunFormatter.normalize("12 345 678 k"))
        assertEquals("", RunFormatter.normalize(null))
        assertEquals("", RunFormatter.normalize("   "))
    }

    @Test
    fun `formatea el RUN con puntos y guion`() {
        assertEquals("12.345.678-5", RunFormatter.format("123456785"))
        assertEquals("12.345.678-5", RunFormatter.format("12.345.678-5"))
        assertEquals("11.111.111-1", RunFormatter.format("111111111"))
        assertEquals("20.000.003-K", RunFormatter.format("20000003K"))
    }

    @Test
    fun `mantiene valores demasiado cortos sin formatear`() {
        assertEquals("", RunFormatter.format(""))
        assertEquals("1", RunFormatter.format("1"))
    }
}
