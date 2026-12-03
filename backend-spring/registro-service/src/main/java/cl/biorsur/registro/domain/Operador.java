package cl.biorsur.registro.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Operador registrado por RUN. Persistido en H2 mediante JPA.
 * Se mantienen los mismos nombres de campo que consumia la app Android.
 */
@Entity
@Table(name = "operadores", uniqueConstraints = @UniqueConstraint(columnNames = "run"))
public class Operador {

    @Id
    @Column(length = 40)
    private String id;

    @Column(nullable = false, unique = true, length = 9)
    private String run;

    @Column(name = "run_formateado", length = 20)
    private String runFormateado;

    @Column(length = 80)
    private String nombre;

    @Column(name = "creado_en", length = 40)
    private String creadoEn;

    public Operador() {
    }

    public Operador(String id, String run, String runFormateado, String nombre, String creadoEn) {
        this.id = id;
        this.run = run;
        this.runFormateado = runFormateado;
        this.nombre = nombre;
        this.creadoEn = creadoEn;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getRun() {
        return run;
    }

    public void setRun(String run) {
        this.run = run;
    }

    public String getRunFormateado() {
        return runFormateado;
    }

    public void setRunFormateado(String runFormateado) {
        this.runFormateado = runFormateado;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getCreadoEn() {
        return creadoEn;
    }

    public void setCreadoEn(String creadoEn) {
        this.creadoEn = creadoEn;
    }
}
