package cl.biorsur.registro.web;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.biorsur.registro.repo.OperadorRepository;

/**
 * Endpoint publico de salud, usado por la app y los tests para verificar
 * que el microservicio esta arriba y con la base de datos disponible.
 */
@RestController
public class SaludController {

    private final OperadorRepository repository;

    public SaludController(OperadorRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/salud")
    public Map<String, Object> salud() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("estado", "ok");
        body.put("servicio", "registro");
        body.put("version", "1.0.0");
        body.put("operadores", repository.count());
        body.put("hora", Instant.now().toString());
        return body;
    }
}
