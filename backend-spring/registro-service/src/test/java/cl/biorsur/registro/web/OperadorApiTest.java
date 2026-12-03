package cl.biorsur.registro.web;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Pruebas de integracion del microservicio de registro con MockMvc y H2 en memoria.
 */
@SpringBootTest
@AutoConfigureMockMvc
class OperadorApiTest {

    private static final String API_KEY = "biorsur-demo-key";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void saludEsPublicaYNoRequiereApiKey() throws Exception {
        mockMvc.perform(get("/salud"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ok"))
                .andExpect(jsonPath("$.servicio").value("registro"))
                .andExpect(jsonPath("$.operadores").isNumber())
                .andExpect(jsonPath("$.hora").isNotEmpty());
    }

    @Test
    void exigeApiKeyEnLosEndpointsPrivados() throws Exception {
        mockMvc.perform(get("/operadores"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("API key invalida o ausente"));

        mockMvc.perform(get("/operadores").header("X-Api-Key", "clave-mala"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registraValidaListaYEliminaUnOperador() throws Exception {
        String run = "12345678-5";

        mockMvc.perform(post("/operadores")
                        .header("X-Api-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"run\":\"" + run + "\",\"nombre\":\"Ana Soto\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.run").value("123456785"))
                .andExpect(jsonPath("$.runFormateado").value("12.345.678-5"))
                .andExpect(jsonPath("$.nombre").value("Ana Soto"))
                .andExpect(jsonPath("$.id").isNotEmpty());

        mockMvc.perform(post("/operadores/validar")
                        .header("X-Api-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"run\":\"" + run + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valido").value(true))
                .andExpect(jsonPath("$.existe").value(true))
                .andExpect(jsonPath("$.operador.run").value("123456785"));

        mockMvc.perform(get("/operadores").header("X-Api-Key", API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").isNumber())
                .andExpect(jsonPath("$.operadores").isArray());

        mockMvc.perform(get("/operadores/12.345.678-5").header("X-Api-Key", API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.run").value("123456785"));

        mockMvc.perform(delete("/operadores/12.345.678-5").header("X-Api-Key", API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.run").value("123456785"));

        mockMvc.perform(get("/operadores/12.345.678-5").header("X-Api-Key", API_KEY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error", containsString("no esta registrado")));
    }

    @Test
    void rechazaRunDuplicadoCon409() throws Exception {
        String json = "{\"run\":\"11111111-1\",\"nombre\":\"Pedro\"}";

        mockMvc.perform(post("/operadores")
                        .header("X-Api-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/operadores")
                        .header("X-Api-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error", containsString("ya esta registrado")));
    }

    @Test
    void validarRunInvalidoDevuelveValidoFalse() throws Exception {
        mockMvc.perform(post("/operadores/validar")
                        .header("X-Api-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"run\":\"123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valido").value(false))
                .andExpect(jsonPath("$.existe").value(false))
                .andExpect(jsonPath("$.error").value("El RUN debe tener entre 8 y 9 caracteres"));
    }

    @Test
    void rechazaJsonInvalidoYRunInvalidoAlRegistrar() throws Exception {
        mockMvc.perform(post("/operadores")
                        .header("X-Api-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{esto no es json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("JSON invalido"));

        mockMvc.perform(post("/operadores")
                        .header("X-Api-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"run\":\"12345678-9\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("El digito verificador del RUN no es valido"));
    }

    @Test
    void rutaDesconocidaDevuelve404Json() throws Exception {
        mockMvc.perform(get("/no-existe").header("X-Api-Key", API_KEY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Ruta no encontrada"));
    }
}
