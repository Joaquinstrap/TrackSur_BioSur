package cl.biorsur.registro;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microservicio de registro de operadores (puerto 3001).
 *
 * Escanea tambien cl.biorsur.common para reutilizar filtros de API key,
 * cabeceras de seguridad, CORS y manejo de errores.
 */
@SpringBootApplication(scanBasePackages = "cl.biorsur")
public class RegistroApplication {

    public static void main(String[] args) {
        SpringApplication.run(RegistroApplication.class, args);
    }
}
