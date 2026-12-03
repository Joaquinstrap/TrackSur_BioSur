package cl.biorsur.antecedentes.web;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import cl.biorsur.antecedentes.domain.Antecedente;
import cl.biorsur.antecedentes.service.AntecedentesService;

/**
 * API REST de antecedentes. Mantiene las rutas y respuestas que ya
 * consumia la app Android (incluido el resumen por RUN).
 */
@RestController
@RequestMapping("/antecedentes")
public class AntecedenteController {

    private final AntecedentesService service;

    public AntecedenteController(AntecedentesService service) {
        this.service = service;
    }

    @GetMapping
    public Map<String, Object> listar(
            @RequestParam(required = false) String run,
            @RequestParam(required = false) String texto,
            @RequestParam(required = false) String soloEntregados) {

        List<Antecedente> antecedentes = service.listar(run, texto, soloEntregados);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("total", antecedentes.size());
        body.put("antecedentes", antecedentes);
        return body;
    }

    @GetMapping("/resumen/por-run")
    public Map<String, Object> resumenPorRun() {
        List<Map<String, Object>> resumen = service.resumenPorRun();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("total", resumen.size());
        body.put("resumen", resumen);
        return body;
    }

    @GetMapping("/{id}")
    public Antecedente obtener(@PathVariable String id) {
        return service.obtener(id);
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> crear(
            @RequestBody(required = false) Map<String, Object> body) {

        Map<String, Object> result = service.crear(body == null ? Map.of() : body);
        boolean creado = Boolean.TRUE.equals(result.get("creado"));
        return ResponseEntity.status(creado ? HttpStatus.CREATED : HttpStatus.OK).body(result);
    }

    @PutMapping("/{id}")
    public Antecedente actualizar(
            @PathVariable String id,
            @RequestBody(required = false) Map<String, Object> body) {
        return service.actualizar(id, body == null ? Map.of() : body);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> eliminar(@PathVariable String id) {
        service.eliminar(id);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("eliminado", true);
        body.put("id", id);
        return body;
    }
}
