package com.example.tracksur_biosur.data.remote

import org.junit.Assert.assertEquals
import org.junit.Test

class RemoteUrlTest {

    @Test
    fun `normaliza la URL base y agrega http si falta`() {
        assertEquals("http://192.168.18.91:3001", RemoteUrl.normalizeBaseUrl("192.168.18.91:3001"))
        assertEquals("http://192.168.18.91:3001", RemoteUrl.normalizeBaseUrl(" http://192.168.18.91:3001/ "))
        assertEquals("https://servidor.cl", RemoteUrl.normalizeBaseUrl("https://servidor.cl/"))
        assertEquals("", RemoteUrl.normalizeBaseUrl(null))
        assertEquals("", RemoteUrl.normalizeBaseUrl("   "))
    }

    @Test
    fun `une la base con la ruta sin duplicar barras`() {
        assertEquals(
            "http://192.168.18.91:3001/operadores",
            RemoteUrl.join("192.168.18.91:3001/", "/operadores")
        )
        assertEquals(
            "http://192.168.18.91:3002/antecedentes",
            RemoteUrl.join("http://192.168.18.91:3002", "antecedentes")
        )
    }

    @Test
    fun `construye query string omitiendo valores vacios`() {
        assertEquals("", RemoteUrl.buildQuery(mapOf("run" to null, "texto" to "  ")))
        assertEquals("run=123456785", RemoteUrl.buildQuery(mapOf("run" to "123456785")))
        assertEquals(
            "run=123456785&texto=camara+ductos",
            RemoteUrl.buildQuery(mapOf("run" to "123456785", "texto" to "camara ductos"))
        )
    }

    @Test
    fun `codifica segmentos de ruta`() {
        assertEquals("12.345.678-5", RemoteUrl.encodePathSegment("12.345.678-5"))
        assertEquals("20000003-K", RemoteUrl.encodePathSegment("20000003-K"))
        assertEquals("a%20b", RemoteUrl.encodePathSegment("a b"))
    }
}
