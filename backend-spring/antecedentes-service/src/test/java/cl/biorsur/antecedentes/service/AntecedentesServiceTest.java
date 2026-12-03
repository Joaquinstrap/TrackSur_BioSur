package cl.biorsur.antecedentes.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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

import cl.biorsur.antecedentes.domain.Antecedente;
import cl.biorsur.antecedentes.repo.AntecedenteRepository;
import cl.biorsur.common.web.ApiException;

@ExtendWith(MockitoExtension.class)
class AntecedentesServiceTest {

    @Mock
    private AntecedenteRepository repository;

    @InjectMocks
    private AntecedentesService service;

    private Antecedente entidad(String id, String clientId, String run, long timestamp,
            boolean draft, String categoria) {
        Antecedente item = new Antecedente();
        item.setId(id);
        item.setClientId(clientId);
        item.setCategoria(categoria);
        item.setDescripcion("Descripcion de " + categoria);
        item.setTimestamp(timestamp);
        item.setDraft(draft);
        item.setOperatorRun(run);
        item.setOperatorRunFormateado(run == null ? null : "12.345.678-5");
        item.setCreadoEn("2026-12-01T10:00:00Z");
        item.setActualizadoEn("2026-12-01T10:00:00Z");
        return item;
    }

    @Test
    void crearNuevoAntecedenteNormalizaElRunYAsignaId() {
        when(repository.findFirstByClientIdOrderByActualizadoEnDesc("cli-1"))
                .thenReturn(Optional.empty());
        when(repository.save(any(Antecedente.class))).thenAnswer(inv -> inv.getArgument(0));

        Map<String, Object> result = service.crear(Map.of(
                "clientId", "cli-1",
                "categoria", "Fuga",
                "descripcion", "Se detecto una fuga",
                "operatorRun", "12.345.678-5",
                "timestamp", 1_700_000_000_000L));

        assertEquals(true, result.get("creado"));
        Antecedente creado = (Antecedente) result.get("antecedente");
        assertNotNull(creado.getId());
        assertEquals("123456785", creado.getOperatorRun());
        assertEquals("12.345.678-5", creado.getOperatorRunFormateado());
        assertEquals(1_700_000_000_000L, creado.getTimestamp());
        assertFalse(creado.isDraft());
        assertNotNull(creado.getCreadoEn());
        assertNotNull(creado.getActualizadoEn());
    }

    @Test
    void crearConClientIdExistenteActualizaSinDuplicar() {
        Antecedente existente = entidad("id-1", "cli-1", "123456785",
                1_700_000_000_000L, false, "Fuga");
        when(repository.findFirstByClientIdOrderByActualizadoEnDesc("cli-1"))
                .thenReturn(Optional.of(existente));
        when(repository.save(any(Antecedente.class))).thenAnswer(inv -> inv.getArgument(0));

        Map<String, Object> result = service.crear(Map.of(
                "clientId", "cli-1",
                "categoria", "Fuga actualizada",
                "descripcion", "Nueva descripcion"));

        assertEquals(false, result.get("creado"));
        Antecedente actualizado = (Antecedente) result.get("antecedente");
        assertEquals("id-1", actualizado.getId());
        assertEquals("Fuga actualizada", actualizado.getCategoria());
        assertEquals("2026-12-01T10:00:00Z", actualizado.getCreadoEn());
        assertNotNull(actualizado.getActualizadoEn());
    }

    @Test
    void crearExigeCategoriaYDescripcion() {
        ApiException sinCategoria = assertThrows(ApiException.class,
                () -> service.crear(Map.of("descripcion", "Texto")));
        assertEquals(400, sinCategoria.getStatus());
        assertEquals("categoria", sinCategoria.getCampo());

        ApiException sinDescripcion = assertThrows(ApiException.class,
                () -> service.crear(Map.of("categoria", "Fuga")));
        assertEquals(400, sinDescripcion.getStatus());
        assertEquals("descripcion", sinDescripcion.getCampo());

        verify(repository, never()).save(any(Antecedente.class));
    }

    @Test
    void crearValidaRunTimestampYBooleano() {
        ApiException run = assertThrows(ApiException.class, () -> service.crear(Map.of(
                "categoria", "Fuga", "descripcion", "Texto", "operatorRun", "12345678-9")));
        assertEquals("operatorRun", run.getCampo());

        ApiException timestamp = assertThrows(ApiException.class, () -> service.crear(Map.of(
                "categoria", "Fuga", "descripcion", "Texto", "timestamp", "no-numerico")));
        assertEquals("timestamp", timestamp.getCampo());

        ApiException draft = assertThrows(ApiException.class, () -> service.crear(Map.of(
                "categoria", "Fuga", "descripcion", "Texto", "isDraft", "si")));
        assertEquals("isDraft", draft.getCampo());
    }

    @Test
    void listarFiltraPorRunTextoYEntregados() {
        Antecedente entregadoA = entidad("1", "c1", "111111111", 10L, false, "Fuga");
        Antecedente borradorA = entidad("2", "c2", "111111111", 20L, true, "Fuga");
        Antecedente entregadoB = entidad("3", "c3", "222222222", 30L, false, "Mantenimiento");
        when(repository.findAll()).thenReturn(List.of(entregadoA, borradorA, entregadoB));

        List<Antecedente> soloEntregados = service.listar("11.111.111-1", null, "true");
        assertEquals(1, soloEntregados.size());
        assertEquals("1", soloEntregados.get(0).getId());

        List<Antecedente> porTexto = service.listar(null, "mantenimiento", null);
        assertEquals(1, porTexto.size());
        assertEquals("3", porTexto.get(0).getId());

        List<Antecedente> todos = service.listar(null, null, "false");
        assertEquals(3, todos.size());
        // Orden descendente por timestamp.
        assertEquals("3", todos.get(0).getId());
    }

    @Test
    void actualizarConservaCreadoEnYReemplazaCampos() {
        Antecedente existente = entidad("id-1", "cli-1", "123456785",
                1_700_000_000_000L, false, "Fuga");
        when(repository.findById("id-1")).thenReturn(Optional.of(existente));
        when(repository.save(any(Antecedente.class))).thenAnswer(inv -> inv.getArgument(0));

        Antecedente actualizado = service.actualizar("id-1",
                Map.of("categoria", "Mantenimiento", "isDraft", true));

        assertEquals("Mantenimiento", actualizado.getCategoria());
        assertEquals("Descripcion de Fuga", actualizado.getDescripcion());
        assertEquals("2026-12-01T10:00:00Z", actualizado.getCreadoEn());
        assertTrue(actualizado.isDraft());
    }

    @Test
    void actualizarOEliminarInexistenteDevuelve404() {
        when(repository.findById("no-existe")).thenReturn(Optional.empty());

        ApiException actualizar = assertThrows(ApiException.class,
                () -> service.actualizar("no-existe", Map.of("categoria", "X")));
        assertEquals(404, actualizar.getStatus());

        ApiException eliminar = assertThrows(ApiException.class,
                () -> service.eliminar("no-existe"));
        assertEquals(404, eliminar.getStatus());
        verify(repository, never()).delete(any(Antecedente.class));
    }

    @Test
    void eliminarBorraElAntecedenteExistente() {
        Antecedente existente = entidad("id-1", "cli-1", "123456785", 1L, false, "Fuga");
        when(repository.findById("id-1")).thenReturn(Optional.of(existente));

        Antecedente eliminado = service.eliminar("id-1");

        assertEquals("id-1", eliminado.getId());
        verify(repository).delete(existente);
    }

    @Test
    void obtenerDevuelveElAntecedenteO404() {
        Antecedente existente = entidad("id-1", "cli-1", "123456785", 1L, false, "Fuga");
        when(repository.findById("id-1")).thenReturn(Optional.of(existente));
        assertEquals("id-1", service.obtener("id-1").getId());

        when(repository.findById("id-2")).thenReturn(Optional.empty());
        assertEquals(404, assertThrows(ApiException.class,
                () -> service.obtener("id-2")).getStatus());
    }

    @Test
    void resumenPorRunAgrupaSoloEntregadosYOrdenaPorTotal() {
        Antecedente a1 = entidad("1", "c1", "111111111", 1L, false, "Fuga");
        Antecedente a2 = entidad("2", "c2", "111111111", 2L, false, "Fuga");
        Antecedente b1 = entidad("3", "c3", "222222222", 3L, false, "Mantenimiento");
        Antecedente borrador = entidad("4", "c4", "333333333", 4L, true, "Borrador");
        Antecedente sinRun = entidad("5", "c5", null, 5L, false, "Sin run");
        when(repository.findAll()).thenReturn(List.of(a1, a2, b1, borrador, sinRun));

        List<Map<String, Object>> resumen = service.resumenPorRun();

        assertEquals(2, resumen.size());
        assertEquals("111111111", resumen.get(0).get("run"));
        assertEquals(2, resumen.get(0).get("total"));
        assertEquals("222222222", resumen.get(1).get("run"));
        assertEquals(1, resumen.get(1).get("total"));
    }

    @Test
    void camposOpcionalesSeLimpianYSeGuardanComoNulos() {
        when(repository.findFirstByClientIdOrderByActualizadoEnDesc("cli-1"))
                .thenReturn(Optional.empty());
        when(repository.save(any(Antecedente.class))).thenAnswer(inv -> inv.getArgument(0));

        Map<String, Object> result = service.crear(Map.of(
                "clientId", "cli-1",
                "categoria", "Fuga",
                "descripcion", "Texto",
                "equipos", "   ",
                "photoPath", ""));

        Antecedente creado = (Antecedente) result.get("antecedente");
        assertNull(creado.getEquipos());
        assertNull(creado.getPhotoPath());
        assertNull(creado.getOperatorRun());
    }
}
