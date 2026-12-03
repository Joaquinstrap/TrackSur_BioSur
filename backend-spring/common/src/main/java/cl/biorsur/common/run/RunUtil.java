package cl.biorsur.common.run;

/**
 * Utilidades para normalizar, validar y formatear RUN chilenos.
 *
 * Se comparten entre los dos microservicios para que el identificador del
 * operador sea siempre el mismo: sin puntos, sin guion y en mayusculas.
 */
public final class RunUtil {

    private RunUtil() {
    }

    public static String normalize(String value) {
        if (value == null) {
            return "";
        }
        return value.trim().toUpperCase().replaceAll("[.\\-\\s]", "");
    }

    public static String calculateDv(String body) {
        int sum = 0;
        int multiplier = 2;

        for (int i = body.length() - 1; i >= 0; i -= 1) {
            int digit = body.charAt(i) - '0';
            sum += digit * multiplier;
            multiplier = multiplier == 7 ? 2 : multiplier + 1;
        }

        int remainder = 11 - (sum % 11);
        if (remainder == 11) {
            return "0";
        }
        if (remainder == 10) {
            return "K";
        }
        return String.valueOf(remainder);
    }

    public static RunValidation validate(String value) {
        String run = normalize(value);

        if (run.isEmpty()) {
            return new RunValidation(false, "", "El RUN es obligatorio");
        }

        if (run.length() < 8 || run.length() > 9) {
            return new RunValidation(false, run, "El RUN debe tener entre 8 y 9 caracteres");
        }

        String body = run.substring(0, run.length() - 1);
        String dv = run.substring(run.length() - 1);

        if (!body.matches("\\d+")) {
            return new RunValidation(false, run, "El cuerpo del RUN debe contener solo digitos");
        }

        if (!calculateDv(body).equals(dv)) {
            return new RunValidation(false, run, "El digito verificador del RUN no es valido");
        }

        return new RunValidation(true, run, null);
    }

    public static String format(String value) {
        String run = normalize(value);
        if (run.length() < 2) {
            return run;
        }

        String body = run.substring(0, run.length() - 1);
        String dv = run.substring(run.length() - 1);

        StringBuilder grouped = new StringBuilder();
        int count = 0;
        for (int i = body.length() - 1; i >= 0; i -= 1) {
            grouped.append(body.charAt(i));
            count += 1;
            if (count % 3 == 0 && i > 0) {
                grouped.append('.');
            }
        }

        return grouped.reverse().toString() + "-" + dv;
    }

    public record RunValidation(boolean valido, String run, String error) {
    }
}
