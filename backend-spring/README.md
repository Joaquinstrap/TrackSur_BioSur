# Backend Spring Boot – Bitácora de Servicios

Dos microservicios independientes con **Spring Boot 3.5.16**, **Spring Data JPA** y **H2 en archivo**. Mantienen las rutas, respuestas y el esquema de seguridad por `X-Api-Key` que consume la app Android.

## Módulos

| Módulo | Puerto | Responsabilidad |
|---|---|---|
| `common` | — | RUN (módulo 11), filtros de API key/rate limit/cabeceras, CORS y manejo global de errores |
| `registro-service` | `3001` | Registro y validación de operadores |
| `antecedentes-service` | `3002` | CRUD de informes de terreno, filtros y resumen por RUN |

## Requisitos

- JDK 17.
- Gradle wrapper incluido (8.10.2). No hace falta instalar Gradle.

## Compilar y probar

```powershell
$env:JAVA_HOME="C:\Users\Acer\.jdks\temurin-17.0.20.1"
.\gradlew.bat test --no-daemon --console=plain
.\gradlew.bat bootJar --no-daemon --console=plain
```

Resultado esperado: **39 pruebas OK** (5 common + 17 registro + 17 antecedentes).

## Ejecutar

```powershell
java -jar registro-service\build\libs\registro-service-1.0.0.jar
java -jar antecedentes-service\build\libs\antecedentes-service-1.0.0.jar
```

Cada JAR debe ejecutarse desde la raíz `backend-spring/` para que la base H2 quede en `backend-spring/data/`.

Verificar:

```powershell
Invoke-RestMethod http://localhost:3001/salud
Invoke-RestMethod http://localhost:3002/salud
```

## Configuración

Variables de entorno opcionales:

| Variable | Valor por defecto | Descripción |
|---|---|---|
| `API_KEY` | `biorsur-demo-key` | Clave exigida en `X-Api-Key` |
| `RATE_LIMIT_MAX` | `240` | Peticiones por minuto por IP |
| `PORT` / `SERVER_PORT` | `3001` y `3002` | Puerto de cada servicio |

Propiedades relevantes en `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:h2:file:./data/registro;AUTO_SERVER=TRUE
spring.jpa.hibernate.ddl-auto=update
app.api-key=${API_KEY:biorsur-demo-key}
```

La base de datos es un archivo H2 persistente, por lo que los datos sobreviven a reinicios.

## Consola H2

- Registro: <http://localhost:3001/h2-console>
  - JDBC URL: `jdbc:h2:file:./data/registro`
  - Usuario: `sa`, contraseña vacía
- Antecedentes: <http://localhost:3002/h2-console>
  - JDBC URL: `jdbc:h2:file:./data/antecedentes`
  - Usuario: `sa`, contraseña vacía

La consola está pensada para demostración local. Los filtros de API key no la bloquean para facilitar la defensa.

## Endpoints

### registro-service (3001)

| Método | Ruta | Respuesta |
|---|---|---|
| `GET` | `/salud` | `{estado, servicio, version, operadores, hora}` (público) |
| `GET` | `/operadores` | `{total, operadores}` |
| `POST` | `/operadores` | `201` operador; `409` si el RUN existe |
| `POST` | `/operadores/validar` | `{valido, existe, run, runFormateado, error, operador}` |
| `GET` | `/operadores/{run}` | Operador o `404` |
| `DELETE` | `/operadores/{run}` | Operador eliminado |

### antecedentes-service (3002)

| Método | Ruta | Respuesta |
|---|---|---|
| `GET` | `/salud` | `{estado, servicio, version, antecedentes, hora}` (público) |
| `GET` | `/antecedentes?run=&texto=&soloEntregados=` | `{total, antecedentes}` ordenados por timestamp descendente |
| `GET` | `/antecedentes/resumen/por-run` | `{total, resumen:[{run, runFormateado, total}]}` |
| `GET` | `/antecedentes/{id}` | Antecedente o `404` |
| `POST` | `/antecedentes` | `{creado, antecedente}`; `201` si crea, `200` si actualiza por `clientId` |
| `PUT` | `/antecedentes/{id}` | Antecedente actualizado |
| `DELETE` | `/antecedentes/{id}` | `{eliminado:true, id}` |

## Seguridad

- `X-Api-Key` obligatoria en todos los endpoints salvo `/salud` y la consola H2.
- Respuesta `401`: `{"error":"API key invalida o ausente"}`.
- Límite de peticiones: `429` con `{"error":"Demasiadas peticiones, intente mas tarde"}`.
- Cabeceras: `X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy`, `Cache-Control`.
- CORS abierto para clientes de demostración.

Ejemplo:

```powershell
$h = @{ "X-Api-Key" = "biorsur-demo-key"; "Content-Type" = "application/json" }
Invoke-RestMethod http://localhost:3001/operadores -Method Post -Headers $h `
  -Body '{"run":"12.345.678-5","nombre":"Ana Soto"}'
```

## Pruebas

- `common`: normalización, validación y formato de RUN (5).
- `registro-service`: servicio con repositorio mockeado (10) + API con MockMvc/H2 (7).
- `antecedentes-service`: servicio con repositorio mockeado (11) + API con MockMvc/H2 (6).

Las pruebas usan H2 en memoria y no tocan los archivos de `data/`.
