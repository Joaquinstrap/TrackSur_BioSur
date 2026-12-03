package cl.biorsur.registro.service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.biorsur.common.run.RunUtil;
import cl.biorsur.common.web.ApiException;
import cl.biorsur.registro.domain.Operador;
import cl.biorsur.registro.repo.OperadorRepository;

/**
 * Reglas de negocio del registro de operadores.
 * Valida RUN con modulo 11, evita duplicados y permite consultar/eliminar.
 */
@Service
public class RegistroService {

    private final OperadorRepository repository;

    public RegistroService(OperadorRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<Operador> listar() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Operador obtener(String runRaw) {
        String run = RunUtil.normalize(runRaw);
        if (run.isEmpty()) {
            throw new ApiException(400, "El RUN es obligatorio");
        }

        return repository.findByRun(run)
                .orElseThrow(() -> new ApiException(404,
                        "El operador " + RunUtil.format(run) + " no esta registrado"));
    }

    /**
     * Valida el RUN e indica si ya existe. La app lo usa antes de firmar.
     */
    @Transactional(readOnly = true)
    public Map<String, Object> validar(Object runRaw) {
        String raw = runRaw == null ? null : String.valueOf(runRaw);
        RunUtil.RunValidation validation = RunUtil.validate(raw);

        Map<String, Object> result = new LinkedHashMap<>();
        if (!validation.valido()) {
            result.put("valido", false);
            result.put("existe", false);
            result.put("run", validation.run().isEmpty() ? RunUtil.normalize(raw) : validation.run());
            result.put("runFormateado",
                    validation.run().isEmpty() ? "" : RunUtil.format(validation.run()));
            result.put("error", validation.error());
            result.put("operador", null);
            return result;
        }

        Operador operador = repository.findByRun(validation.run()).orElse(null);
        result.put("valido", true);
        result.put("existe", operador != null);
        result.put("run", validation.run());
        result.put("runFormateado", RunUtil.format(validation.run()));
        result.put("error", null);
        result.put("operador", operador);
        return result;
    }

    @Transactional
    public Operador registrar(Map<String, Object> payload) {
        Object runValue = payload.get("run");
        RunUtil.RunValidation validation =
                RunUtil.validate(runValue == null ? null : String.valueOf(runValue));

        if (!validation.valido()) {
            throw new ApiException(400, validation.error(), "run");
        }

        String nombre = sanitizeName(payload.get("nombre"));

        if (repository.existsByRun(validation.run())) {
            throw new ApiException(409,
                    "El operador " + RunUtil.format(validation.run()) + " ya esta registrado");
        }

        Operador operador = new Operador(
                UUID.randomUUID().toString(),
                validation.run(),
                RunUtil.format(validation.run()),
                nombre,
                Instant.now().toString());

        try {
            return repository.save(operador);
        } catch (DataIntegrityViolationException error) {
            // Condicion de carrera: otro request registro el mismo RUN.
            throw new ApiException(409,
                    "El operador " + RunUtil.format(validation.run()) + " ya esta registrado");
        }
    }

    @Transactional
    public Operador eliminar(String runRaw) {
        String run = RunUtil.normalize(runRaw);
        if (run.isEmpty()) {
            throw new ApiException(400, "El RUN es obligatorio");
        }

        Operador operador = repository.findByRun(run)
                .orElseThrow(() -> new ApiException(404, "Operador no encontrado"));

        repository.delete(operador);
        return operador;
    }

    private String sanitizeName(Object value) {
        if (value == null) {
            return null;
        }
        if (!(value instanceof String text)) {
            throw new ApiException(400, "El campo nombre debe ser texto");
        }

        String clean = text
                .replaceAll("[\\u0000-\\u001f\\u007f]", " ")
                .replaceAll("\\s+", " ")
                .trim();

        if (clean.length() > 80) {
            throw new ApiException(400, "El campo nombre no puede superar 80 caracteres");
        }

        return clean.isEmpty() ? null : clean;
    }
}
