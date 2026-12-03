package cl.biorsur.common.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RunUtilTest {

    @Test
    void normalizaPuntosGuionesYEspacios() {
        assertEquals("123456785", RunUtil.normalize(" 12.345.678-5 "));
        assertEquals("", RunUtil.normalize(null));
    }

    @Test
    void calculaDigitoVerificador() {
        assertEquals("5", RunUtil.calculateDv("12345678"));
        assertEquals("1", RunUtil.calculateDv("11111111"));
        assertEquals("K", RunUtil.calculateDv("6"));
        assertEquals("0", RunUtil.calculateDv("0"));
    }

    @Test
    void validaRunCorrecto() {
        var validation = RunUtil.validate("12.345.678-5");
        assertTrue(validation.valido());
        assertEquals("123456785", validation.run());
        assertNull(validation.error());
    }

    @Test
    void rechazaRunVacioCortoYConDvIncorrecto() {
        assertFalse(RunUtil.validate("").valido());
        assertEquals("El RUN es obligatorio", RunUtil.validate(null).error());

        assertFalse(RunUtil.validate("123").valido());
        assertEquals("El RUN debe tener entre 8 y 9 caracteres", RunUtil.validate("123").error());

        assertFalse(RunUtil.validate("12345678-9").valido());
        assertEquals("El digito verificador del RUN no es valido",
                RunUtil.validate("12345678-9").error());

        assertFalse(RunUtil.validate("ABCDEFGH-1").valido());
        assertEquals("El cuerpo del RUN debe contener solo digitos",
                RunUtil.validate("ABCDEFGH-1").error());
    }

    @Test
    void formateaConPuntosYMiles() {
        assertEquals("12.345.678-5", RunUtil.format("123456785"));
        assertEquals("1.234.567-8", RunUtil.format("12345678"));
        assertEquals("123-4", RunUtil.format("1234"));
        assertEquals("7", RunUtil.format("7"));
    }
}
