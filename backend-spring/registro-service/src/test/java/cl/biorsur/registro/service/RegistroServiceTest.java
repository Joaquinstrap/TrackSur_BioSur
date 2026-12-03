package cl.biorsur.registro.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import cl.biorsur.common.web.ApiException;
import cl.biorsur.registro.domain.Operador;
import cl.biorsur.registro.repo.OperadorRepository;

@ExtendWith(MockitoExtension.class)
class RegistroServiceTest {

    @Mock
    private OperadorRepository repository;

    @InjectMocks
    private RegistroService service;

    private Operador operador(String run) {
        return new Operador("id-1", run, "12.345.678-5", "Ana Soto", "2026-12-02T10:00:00Z");
    }

    @Test
    void registraUnOperadorValidoYNormalizaElRun() {
        when(repository.existsByRun("123456785")).thenReturn(false);
        when(repository.save(any(Operador.class))).thenAnswer(inv -> inv.getArgument(0));

        Operador creado = service.registrar(Map.of("run", "12.345.678-5", "nombre", "  Ana   Soto "));

        assertEquals("123456785", creado.getRun());
        assertEquals("12.345.678-5", creado.getRunFormateado());
        assertEquals("Ana Soto", creado.getNombre());
        verify(repository).save(any(Operador.class));
    }

    @Test
    void rechazaRunInvalidoSinGuardar() {
        ApiException error = assertThrows(ApiException.class,
                () -> service.registrar(Map.of("run", "12345678-9")));

        assertEquals(400, error.getStatus());
        assertEquals("run", error.getCampo());
        verify(repository, never()).save(any(Operador.class));
    }

    @Test
    void rechazaOperadorDuplicado() {
        when(repository.existsByRun("123456785")).thenReturn(true);

        ApiException error = assertThrows(ApiException.class,
                () -> service.registrar(Map.of("run", "12345678-5", "nombre", "Ana")));

        assertEquals(409, error.getStatus());
        assertTrue(error.getMessage().contains("ya esta registrado"));
        verify(repository, never()).save(any(Operador.class));
    }

    @Test
    void validaRunExistenteYDevuelveOperador() {
        when(repository.findByRun("123456785")).thenReturn(Optional.of(operador("123456785")));

        Map<String, Object> result = service.validar("12.345.678-5");

        assertEquals(true, result.get("valido"));
        assertEquals(true, result.get("existe"));
        assertEquals("12.345.678-5", result.get("runFormateado"));
        assertNull(result.get("error"));
        assertTrue(result.get("operador") instanceof Operador);
    }

    @Test
    void validaRunInexistenteEInvalido() {
        when(repository.findByRun("111111111")).thenReturn(Optional.empty());

        Map<String, Object> existente = service.validar("11111111-1");
        assertEquals(true, existente.get("valido"));
        assertEquals(false, existente.get("existe"));

        Map<String, Object> invalido = service.validar("123");
        assertEquals(false, invalido.get("valido"));
        assertEquals(false, invalido.get("existe"));
        assertEquals("El RUN debe tener entre 8 y 9 caracteres", invalido.get("error"));
    }

    @Test
    void obtenerLanzaNotFoundSiNoExiste() {
        when(repository.findByRun("123456785")).thenReturn(Optional.empty());

        ApiException error = assertThrows(ApiException.class,
                () -> service.obtener("12.345.678-5"));

        assertEquals(404, error.getStatus());
        assertTrue(error.getMessage().contains("12.345.678-5"));
    }

    @Test
    void listarDevuelveLosOperadoresDelRepositorio() {
        when(repository.findAll()).thenReturn(List.of(operador("123456785")));

        assertEquals(1, service.listar().size());
    }

    @Test
    void eliminaUnOperadorExistente() {
        Operador existente = operador("123456785");
        when(repository.findByRun("123456785")).thenReturn(Optional.of(existente));

        Operador eliminado = service.eliminar("12.345.678-5");

        assertEquals(existente, eliminado);
        verify(repository).delete(existente);
    }

    @Test
    void eliminarRechazaRunVacioYOperadorInexistente() {
        ApiException vacio = assertThrows(ApiException.class, () -> service.eliminar(" "));
        assertEquals(400, vacio.getStatus());

        when(repository.findByRun("999999999")).thenReturn(Optional.empty());
        ApiException noExiste = assertThrows(ApiException.class,
                () -> service.eliminar("99.999.999-9"));
        assertEquals(404, noExiste.getStatus());
    }

    @Test
    void nombreInvalidoEsRechazado() {
        ApiException error = assertThrows(ApiException.class,
                () -> service.registrar(Map.of("run", "12345678-5", "nombre", 123)));

        assertEquals(400, error.getStatus());
        assertEquals("El campo nombre debe ser texto", error.getMessage());
        assertNull(error.getCampo());
    }
}
