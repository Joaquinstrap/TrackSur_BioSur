package cl.biorsur.antecedentes.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/**
 * Antecedente (informe de terreno). Persistido en H2 mediante JPA.
 * Conserva los nombres de campo que ya usa la app Android.
 */
@Entity
@Table(name = "antecedentes", indexes = {
        @Index(name = "idx_antecedentes_client_id", columnList = "client_id"),
        @Index(name = "idx_antecedentes_run", columnList = "operator_run")
})
public class Antecedente {

    @Id
    @Column(length = 40)
    private String id;

    @Column(name = "client_id", length = 160)
    private String clientId;

    @Column(nullable = false, length = 120)
    private String categoria;

    @Column(nullable = false, length = 5000)
    private String descripcion;

    @Column(name = "reporte_ts")
    private long timestamp;

    @Column(name = "photo_path", length = 4000)
    private String photoPath;

    @Column(name = "extracted_text_ocr", length = 20000)
    private String extractedTextOcr;

    @Column(length = 2000)
    private String equipos;

    @Column(name = "is_draft")
    private boolean isDraft;

    @Column(name = "operator_run", length = 9)
    private String operatorRun;

    @Column(name = "operator_run_formateado", length = 20)
    private String operatorRunFormateado;

    @Column(name = "creado_en", length = 40)
    private String creadoEn;

    @Column(name = "actualizado_en", length = 40)
    private String actualizadoEn;

    public Antecedente() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getClientId() {
        return clientId;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String getPhotoPath() {
        return photoPath;
    }

    public void setPhotoPath(String photoPath) {
        this.photoPath = photoPath;
    }

    public String getExtractedTextOcr() {
        return extractedTextOcr;
    }

    public void setExtractedTextOcr(String extractedTextOcr) {
        this.extractedTextOcr = extractedTextOcr;
    }

    public String getEquipos() {
        return equipos;
    }

    public void setEquipos(String equipos) {
        this.equipos = equipos;
    }

    public boolean isDraft() {
        return isDraft;
    }

    public void setDraft(boolean draft) {
        isDraft = draft;
    }

    public String getOperatorRun() {
        return operatorRun;
    }

    public void setOperatorRun(String operatorRun) {
        this.operatorRun = operatorRun;
    }

    public String getOperatorRunFormateado() {
        return operatorRunFormateado;
    }

    public void setOperatorRunFormateado(String operatorRunFormateado) {
        this.operatorRunFormateado = operatorRunFormateado;
    }

    public String getCreadoEn() {
        return creadoEn;
    }

    public void setCreadoEn(String creadoEn) {
        this.creadoEn = creadoEn;
    }

    public String getActualizadoEn() {
        return actualizadoEn;
    }

    public void setActualizadoEn(String actualizadoEn) {
        this.actualizadoEn = actualizadoEn;
    }
}
