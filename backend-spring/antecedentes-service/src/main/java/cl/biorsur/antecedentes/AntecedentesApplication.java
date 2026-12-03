package cl.biorsur.antecedentes;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microservicio de antecedentes de terreno (puerto 3002).
 *
 * Escanea tambien cl.biorsur.common para reutilizar filtros de API key,
 * cabeceras de seguridad, CORS y manejo de errores.
 */
@SpringBootApplication(scanBasePackages = "cl.biorsur")
public class AntecedentesApplication {

    public static void main(String[] args) {
        SpringApplication.run(AntecedentesApplication.class, args);
    }
}
