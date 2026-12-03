package cl.biorsur.antecedentes.web;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;

/**
 * Pruebas de integracion del microservicio de antecedentes con MockMvc y H2.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AntecedenteApiTest {

    private static final String API_KEY = "biorsur-demo-key";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void saludEsPublicaYExigeApiKeyEnElResto() throws Exception {
        mockMvc.perform(get("/salud"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ok"))
                .andExpect(jsonPath("$.servicio").value("antecedentes"))
                .andExpect(jsonPath("$.antecedentes").isNumber());

        mockMvc.perform(get("/antecedentes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("API key invalida o ausente"));
    }

    @Test
    void flujoCompletoCrudYResumen() throws Exception {
        String clientId = "api-cli-1";
        String run = "22222222-2";
        String body = "{\"clientId\":\"" + clientId + "\","
                + "\"categoria\":\"Fuga\","
                + "\"descripcion\":\"Se detecto una fuga en terreno\","
                + "\"operatorRun\":\"" + run + "\","
                + "\"timestamp\":1733000000000}";

        MvcResult creado = mockMvc.perform(post("/antecedentes")
                        .header("X-Api-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.creado").value(true))
                .andExpect(jsonPath("$.antecedente.operatorRun").value("222222222"))
                .andExpect(jsonPath("$.antecedente.operatorRunFormateado").value("22.222.222-2"))
                .andExpect(jsonPath("$.antecedente.clientId").value(clientId))
                .andReturn();

        String id = JsonPath.read(creado.getResponse().getContentAsString(), "$.antecedente.id");

        // Mismo clientId: sincronizacion idempotente, no duplica.
        mockMvc.perform(post("/antecedentes")
                        .header("X-Api-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body.replace("Se detecto una fuga en terreno",
                                "Se detecto una fuga actualizada")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.creado").value(false))
                .andExpect(jsonPath("$.antecedente.id").value(id))
                .andExpect(jsonPath("$.antecedente.descripcion")
                        .value("Se detecto una fuga actualizada"));

        mockMvc.perform(get("/antecedentes")
                        .header("X-Api-Key", API_KEY)
                        .param("run", run)
                        .param("texto", "actualizada")
                        .param("soloEntregados", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.antecedentes[0].id").value(id));

        mockMvc.perform(get("/antecedentes/" + id).header("X-Api-Key", API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.categoria").value("Fuga"));

        mockMvc.perform(put("/antecedentes/" + id)
                        .header("X-Api-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categoria\":\"Mantenimiento\",\"isDraft\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoria").value("Mantenimiento"))
                .andExpect(jsonPath("$.descripcion").value("Se detecto una fuga actualizada"));

        mockMvc.perform(get("/antecedentes/resumen/por-run").header("X-Api-Key", API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").isNumber())
                .andExpect(jsonPath("$.resumen").isArray());

        mockMvc.perform(delete("/antecedentes/" + id).header("X-Api-Key", API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eliminado").value(true))
                .andExpect(jsonPath("$.id").value(id));

        mockMvc.perform(get("/antecedentes/" + id).header("X-Api-Key", API_KEY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Antecedente no encontrado"));
    }

    @Test
    void rechazaCamposObligatoriosYFormatoInvalido() throws Exception {
        mockMvc.perform(post("/antecedentes")
                        .header("X-Api-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categoria\":\"Fuga\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("El campo descripcion es obligatorio"))
                .andExpect(jsonPath("$.detalles.campo").value("descripcion"));

        mockMvc.perform(post("/antecedentes")
                        .header("X-Api-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categoria\":\"Fuga\",\"descripcion\":\"Texto\","
                                + "\"operatorRun\":\"12345678-9\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.campo").value("operatorRun"));

        mockMvc.perform(post("/antecedentes")
                        .header("X-Api-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categoria\":\"Fuga\",\"descripcion\":\"Texto\","
                                + "\"timestamp\":-5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.campo").value("timestamp"));
    }

    @Test
    void rechazaJsonInvalido() throws Exception {
        mockMvc.perform(post("/antecedentes")
                        .header("X-Api-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{esto no es json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("JSON invalido"));
    }

    @Test
    void rutaDesconocidaDevuelve404Json() throws Exception {
        mockMvc.perform(get("/ruta-inexistente").header("X-Api-Key", API_KEY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Ruta no encontrada"));
    }

    @Test
    void rechazaPutYEliminarDeUnIdInexistente() throws Exception {
        mockMvc.perform(put("/antecedentes/no-existe")
                        .header("X-Api-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categoria\":\"X\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error", containsString("no encontrado")));

        mockMvc.perform(delete("/antecedentes/no-existe").header("X-Api-Key", API_KEY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error", containsString("no encontrado")));
    }
}
