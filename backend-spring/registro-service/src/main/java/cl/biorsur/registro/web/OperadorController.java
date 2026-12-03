package cl.biorsur.registro.web;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.biorsur.registro.domain.Operador;
import cl.biorsur.registro.service.RegistroService;

/**
 * API REST del microservicio de registro.
 * Mantiene las rutas y respuestas que ya consumia la app Android.
 */
@RestController
@RequestMapping("/operadores")
public class OperadorController {

    private final RegistroService service;

    public OperadorController(RegistroService service) {
        this.service = service;
    }

    @GetMapping
    public Map<String, Object> listar() {
        List<Operador> operadores = service.listar();
        return Map.of("total", operadores.size(), "operadores", operadores);
    }

    @PostMapping
    public ResponseEntity<Operador> registrar(
            @RequestBody(required = false) Map<String, Object> body) {
        Operador operador = service.registrar(body == null ? Map.of() : body);
        return ResponseEntity.status(HttpStatus.CREATED).body(operador);
    }

    @PostMapping("/validar")
    public Map<String, Object> validar(
            @RequestBody(required = false) Map<String, Object> body) {
        Object run = body == null ? null : body.get("run");
        return service.validar(run);
    }

    @GetMapping("/{run}")
    public Operador obtener(@PathVariable String run) {
        return service.obtener(run);
    }

    @DeleteMapping("/{run}")
    public Operador eliminar(@PathVariable String run) {
        return service.eliminar(run);
    }
}
