package com.example.tracksur_biosur.data.remote

import com.example.tracksur_biosur.domain.model.FieldReport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AntecedentePayloadTest {

    private val report = FieldReport(
        id = 7,
        categoria = "Mantenimiento preventivo general",
        descripcion = "Se reviso la bomba principal",
        timestamp = 1764620000000L,
        photoPath = "foto1|foto2",
        extractedTextOcr = null,
        operatorRun = "12.345.678-5",
        equipos = "Bomba principal",
        isDraft = false
    )

    @Test
    fun `construye el clientId estable por dispositivo e id local`() {
        assertEquals("android-device-1-7", AntecedentePayload.clientIdFor(7, "device-1"))
        assertEquals("android-device-2-7", AntecedentePayload.clientIdFor(7, "device-2"))
        assertEquals("android-device-1-8", AntecedentePayload.clientIdFor(8, "device-1"))
    }

    @Test
    fun `mapea todos los campos del informe`() {
        val payload = AntecedentePayload.build(report, "device-1")

        assertEquals(9, payload.size)
        assertEquals("android-device-1-7", payload["clientId"])
        assertEquals("Mantenimiento preventivo general", payload["categoria"])
        assertEquals("Se reviso la bomba principal", payload["descripcion"])
        assertEquals(1764620000000L, payload["timestamp"])
        assertEquals("foto1|foto2", payload["photoPath"])
        assertNull(payload["extractedTextOcr"])
        assertEquals("12.345.678-5", payload["operatorRun"])
        assertEquals("Bomba principal", payload["equipos"])
        assertEquals(false, payload["isDraft"])
    }
}
