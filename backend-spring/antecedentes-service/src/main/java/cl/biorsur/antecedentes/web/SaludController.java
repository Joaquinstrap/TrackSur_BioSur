package cl.biorsur.antecedentes.web;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.biorsur.antecedentes.repo.AntecedenteRepository;

/**
 * Endpoint publico de salud, usado por la app y los tests para verificar
 * que el microservicio esta arriba y con la base de datos disponible.
 */
@RestController
public class SaludController {

    private final AntecedenteRepository repository;

    public SaludController(AntecedenteRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/salud")
    public Map<String, Object> salud() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("estado", "ok");
        body.put("servicio", "antecedentes");
        body.put("version", "1.0.0");
        body.put("antecedentes", repository.count());
        body.put("hora", Instant.now().toString());
        return body;
    }
}
