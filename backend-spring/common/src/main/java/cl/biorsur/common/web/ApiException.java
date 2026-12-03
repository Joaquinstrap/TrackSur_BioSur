package cl.biorsur.common.web;

/**
 * Error controlado de la API. El manejador global lo traduce al mismo
 * contrato JSON que usaba el backend Node: { "error": "...", "detalles": ... }.
 */
public class ApiException extends RuntimeException {

    private final int status;
    private final String campo;

    public ApiException(int status, String message) {
        this(status, message, null);
    }

    public ApiException(int status, String message, String campo) {
        super(message);
        this.status = status;
        this.campo = campo;
    }

    public int getStatus() {
        return status;
    }

    public String getCampo() {
        return campo;
    }
}
