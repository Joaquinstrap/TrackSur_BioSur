package cl.biorsur.antecedentes.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.biorsur.antecedentes.domain.Antecedente;
import cl.biorsur.antecedentes.repo.AntecedenteRepository;
import cl.biorsur.common.run.RunUtil;
import cl.biorsur.common.web.ApiException;

/**
 * Reglas de negocio de los antecedentes de terreno.
 *
 * La creacion es idempotente por clientId: si la app reintenta la
 * sincronizacion, se actualiza el registro existente en vez de duplicarlo.
 */
@Service
public class AntecedentesService {

    private static final int MAX_CLIENT_ID = 160;
    private static final int MAX_CATEGORIA = 120;
    private static final int MAX_DESCRIPCION = 5000;
    private static final int MAX_PHOTO_PATH = 4000;
    private static final int MAX_OCR = 20000;
    private static final int MAX_EQUIPOS = 2000;

    private final AntecedenteRepository repository;

    public AntecedentesService(AntecedenteRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<Antecedente> listar(String run, String texto, String soloEntregados) {
        String runFiltro = run == null || run.isBlank() ? null : RunUtil.normalize(run);
        String busqueda = texto == null ? "" : texto.trim().toLowerCase(Locale.ROOT);
        boolean soloEntregadosBool = "true".equals(soloEntregados);

        List<Antecedente> items = new ArrayList<>(repository.findAll());
        items.removeIf(item -> {
            if (runFiltro != null && !runFiltro.equals(item.getOperatorRun())) {
                return true;
            }
            if (soloEntregadosBool && item.isDraft()) {
                return true;
            }
            if (!busqueda.isEmpty()) {
                String searchable = String.join(" ",
                                nullToEmpty(item.getCategoria()),
                                nullToEmpty(item.getDescripcion()),
                                nullToEmpty(item.getEquipos()),
                                nullToEmpty(item.getOperatorRunFormateado()))
                        .toLowerCase(Locale.ROOT);
                return !searchable.contains(busqueda);
            }
            return false;
        });

        items.sort(Comparator.comparingLong(Antecedente::getTimestamp).reversed());
        return items;
    }

    @Transactional(readOnly = true)
    public Antecedente obtener(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new ApiException(404, "Antecedente no encontrado"));
    }

    @Transactional
    public Map<String, Object> crear(Map<String, Object> payload) {
        Fields fields = buildFields(payload, null);

        if (fields.clientId() != null) {
            Antecedente existente = repository
                    .findFirstByClientIdOrderByActualizadoEnDesc(fields.clientId())
                    .orElse(null);

            if (existente != null) {
                aplicar(existente, fields);
                existente.setActualizadoEn(Instant.now().toString());
                Antecedente actualizado = repository.save(existente);
                return resultado(false, actualizado);
            }
        }

        String ahora = Instant.now().toString();
        Antecedente creado = new Antecedente();
        creado.setId(UUID.randomUUID().toString());
        aplicar(creado, fields);
        creado.setCreadoEn(ahora);
        creado.setActualizadoEn(ahora);

        return resultado(true, repository.save(creado));
    }

    @Transactional
    public Antecedente actualizar(String id, Map<String, Object> payload) {
        Antecedente existente = repository.findById(id)
                .orElseThrow(() -> new ApiException(404, "Antecedente no encontrado"));

        Fields fields = buildFields(payload, existente);
        aplicar(existente, fields);
        existente.setActualizadoEn(Instant.now().toString());

        return repository.save(existente);
    }

    @Transactional
    public Antecedente eliminar(String id) {
        Antecedente existente = repository.findById(id)
                .orElseThrow(() -> new ApiException(404, "Antecedente no encontrado"));

        repository.delete(existente);
        return existente;
    }

    /**
     * Resumen de informes entregados por RUN, equivalente al reporte por
     * operador que muestra la app en el historial.
     */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> resumenPorRun() {
        Map<String, Map<String, Object>> agrupado = new LinkedHashMap<>();

        for (Antecedente item : repository.findAll()) {
            if (item.isDraft() || item.getOperatorRun() == null) {
                continue;
            }

            Map<String, Object> entry = agrupado.computeIfAbsent(item.getOperatorRun(), run -> {
                Map<String, Object> nuevo = new LinkedHashMap<>();
                nuevo.put("run", run);
                nuevo.put("runFormateado",
                        item.getOperatorRunFormateado() == null
                                ? RunUtil.format(run)
                                : item.getOperatorRunFormateado());
                nuevo.put("total", 0);
                return nuevo;
            });

            entry.put("total", ((int) entry.get("total")) + 1);
        }

        List<Map<String, Object>> resumen = new ArrayList<>(agrupado.values());
        resumen.sort(Comparator
                .comparingInt((Map<String, Object> entry) -> (int) entry.get("total")).reversed()
                .thenComparing(entry -> String.valueOf(entry.get("run"))));
        return resumen;
    }

    private Map<String, Object> resultado(boolean creado, Antecedente antecedente) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("creado", creado);
        body.put("antecedente", antecedente);
        return body;
    }

    private void aplicar(Antecedente target, Fields fields) {
        target.setClientId(fields.clientId());
        target.setCategoria(fields.categoria());
        target.setDescripcion(fields.descripcion());
        target.setTimestamp(fields.timestamp());
        target.setPhotoPath(fields.photoPath());
        target.setExtractedTextOcr(fields.extractedTextOcr());
        target.setEquipos(fields.equipos());
        target.setDraft(fields.isDraft());
        target.setOperatorRun(fields.operatorRun());
        target.setOperatorRunFormateado(fields.operatorRunFormateado());
    }

    private Fields buildFields(Map<String, Object> payload, Antecedente existing) {
        RunInfo runInfo = optionalRun(resolve(payload, "operatorRun",
                existing == null ? null : existing.getOperatorRun()));

        String clientId = cleanText(resolve(payload, "clientId",
                existing == null ? null : existing.getClientId()), "clientId", false, MAX_CLIENT_ID);

        String categoria = cleanText(resolve(payload, "categoria",
                existing == null ? null : existing.getCategoria()), "categoria", true, MAX_CATEGORIA);

        String descripcion = cleanText(resolve(payload, "descripcion",
                existing == null ? null : existing.getDescripcion()), "descripcion", true, MAX_DESCRIPCION);

        long timestamp = payload.containsKey("timestamp")
                ? optionalTimestamp(payload.get("timestamp"))
                : existing == null ? System.currentTimeMillis() : existing.getTimestamp();

        String photoPath = cleanText(resolve(payload, "photoPath",
                existing == null ? null : existing.getPhotoPath()), "photoPath", false, MAX_PHOTO_PATH);

        String extractedTextOcr = cleanText(resolve(payload, "extractedTextOcr",
                existing == null ? null : existing.getExtractedTextOcr()),
                "extractedTextOcr", false, MAX_OCR);

        String equipos = cleanText(resolve(payload, "equipos",
                existing == null ? null : existing.getEquipos()), "equipos", false, MAX_EQUIPOS);

        boolean isDraft = payload.containsKey("isDraft")
                ? optionalBoolean(payload.get("isDraft"), "isDraft")
                : existing != null && existing.isDraft();

        return new Fields(clientId, categoria, descripcion, timestamp, photoPath,
                extractedTextOcr, equipos, isDraft, runInfo.run(), runInfo.runFormateado());
    }

    private Object resolve(Map<String, Object> payload, String field, Object fallback) {
        return payload.containsKey(field) ? payload.get(field) : fallback;
    }

    private String cleanText(Object value, String field, boolean required, int max) {
        if (value == null) {
            if (required) {
                throw new ApiException(400, "El campo " + field + " es obligatorio", field);
            }
            return null;
        }

        if (!(value instanceof String text)) {
            throw new ApiException(400, "El campo " + field + " debe ser texto", field);
        }

        String clean = text
                .replaceAll("[\\u0000-\\u0008\\u000b\\u000c\\u000e-\\u001f\\u007f]", " ")
                .trim();

        if (required && clean.isEmpty()) {
            throw new ApiException(400, "El campo " + field + " es obligatorio", field);
        }

        if (clean.length() > max) {
            throw new ApiException(400,
                    "El campo " + field + " no puede superar " + max + " caracteres", field);
        }

        return clean.isEmpty() ? null : clean;
    }

    private boolean optionalBoolean(Object value, String field) {
        if (value == null) {
            return false;
        }
        if (!(value instanceof Boolean bool)) {
            throw new ApiException(400, "El campo " + field + " debe ser booleano", field);
        }
        return bool;
    }

    private long optionalTimestamp(Object value) {
        if (value == null) {
            return System.currentTimeMillis();
        }

        double number;
        if (value instanceof Number numeric) {
            number = numeric.doubleValue();
        } else if (value instanceof String text) {
            try {
                number = Double.parseDouble(text);
            } catch (NumberFormatException error) {
                throw new ApiException(400,
                        "El campo timestamp debe ser numerico y positivo", "timestamp");
            }
        } else {
            throw new ApiException(400,
                    "El campo timestamp debe ser numerico y positivo", "timestamp");
        }

        if (!Double.isFinite(number) || number <= 0) {
            throw new ApiException(400,
                    "El campo timestamp debe ser numerico y positivo", "timestamp");
        }
        return (long) number;
    }

    private RunInfo optionalRun(Object value) {
        if (value == null || String.valueOf(value).isEmpty()) {
            return new RunInfo(null, null);
        }

        RunUtil.RunValidation validation = RunUtil.validate(String.valueOf(value));
        if (!validation.valido()) {
            throw new ApiException(400, validation.error(), "operatorRun");
        }

        return new RunInfo(validation.run(), RunUtil.format(validation.run()));
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private record RunInfo(String run, String runFormateado) {
    }

    private record Fields(
            String clientId,
            String categoria,
            String descripcion,
            long timestamp,
            String photoPath,
            String extractedTextOcr,
            String equipos,
            boolean isDraft,
            String operatorRun,
            String operatorRunFormateado) {
    }
}
