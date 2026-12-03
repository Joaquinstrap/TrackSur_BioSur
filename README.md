# Bitácora de Servicios (BioSur)

![Android](https://img.shields.io/badge/Android-Kotlin%20%2B%20Compose-green?logo=android)
![Spring Boot](https://img.shields.io/badge/Backend-Spring%20Boot%203.5-6DB33F?logo=springboot)
![Base de datos](https://img.shields.io/badge/DB-H2%20(JPA)-blue)
![API externa](https://img.shields.io/badge/API%20externa-Open--Meteo%20%2B%20Retrofit-orange)
![Pruebas](https://img.shields.io/badge/Pruebas-23%20Android%20%2B%2039%20Spring-brightgreen)
![DSY1105](https://img.shields.io/badge/Duoc%20UC-DSY1105-darkblue)

Aplicación móvil nativa para operarios e inspectores de terreno de **BioSur**. Permite registrar servicios, validar el RUN del operador (módulo 11), adjuntar evidencia fotográfica, escanear documentos con OCR, trabajar sin conexión y sincronizar los informes con **dos microservicios propios en Spring Boot**. Además consume una **API externa de clima con Retrofit** y se entrega como **APK firmado**.

> Proyecto de la asignatura **DSY1105 – Desarrollo de Aplicaciones Móviles** (Duoc UC), Evaluación Parcial 4 y defensa de la Evaluación Parcial 5.

---

## 1. Problemática y propuesta

En terreno, los operarios de BioSur registran mantenciones, fugas, muestreos e inspecciones en papel o mensajería. Eso genera pérdida de evidencia, errores de identificación del operador y demoras en la consolidación de informes.

**Bitácora de Servicios** resuelve esto con:

- Un formulario guiado por categorías de servicio.
- Validación del RUN chileno antes de firmar el informe.
- Evidencia fotográfica tomada con la cámara y OCR para digitalizar órdenes de trabajo.
- Persistencia local (Room) para trabajar sin señal.
- Sincronización idempotente con microservicios propios.
- Historial y resumen de informes entregados por RUN.
- Clima actual del lugar de trabajo como información complementaria.

---

## 2. Equipo y contexto académico

| Integrante | Rol | GitHub |
|---|---|---|
| **[Completar nombre]** | Desarrollo Android / UI | `[completar usuario]` |
| **[Completar nombre]** | Backend Spring Boot / pruebas | `[completar usuario]` |

- **Sección:** [completar]
- **Docente:** [completar]
- **Repositorio GitHub:** `[completar URL del repositorio público]`
- **Tablero Trello:** `[completar URL del tablero]`

> Los enlaces y nombres deben completarse antes de la entrega. El repositorio debe ser público y mostrar commits de ambos integrantes.

---

## 3. Arquitectura y tecnologías

```text
┌──────────────────────────────────────────────────────────────┐
│ App Android (Kotlin + Jetpack Compose)                       │
│                                                              │
│  UI ──► ReportViewModel ──► FieldReportRepository             │
│                               │                              │
│              ┌────────────────┼─────────────────┐            │
│              ▼                ▼                 ▼            │
│          Room (offline)   SyncManager      WeatherRepository │
│                           (Retrofit)       (Retrofit)        │
└──────────────┬────────────────┬─────────────────┬────────────┘
               │ HTTP + X-Api-Key│                 │ HTTPS
               ▼                ▼                 ▼
   registro-service:3001   antecedentes-service:3002   Open-Meteo
   Spring Boot + H2        Spring Boot + H2
```

| Capa | Tecnología |
|---|---|
| UI | Kotlin, Jetpack Compose, Material 3, Navigation Compose |
| Presentación | MVVM, `StateFlow`, `ReportUiState`, `ReportViewModel` |
| Dominio | Modelos, repositorios e interfaces, casos de uso (`ValidateRunUseCase`, `SummarizeReportsByRunUseCase`) |
| Persistencia local | Room (SQLite) con migraciones |
| Red propia | `HttpURLConnection` + `SyncManager` contra microservicios |
| API externa | Retrofit 2.11 + Gson + OkHttp (Open-Meteo) |
| Backend | Spring Boot 3.5.16, Spring Web, Spring Data JPA, H2 en archivo |
| Pruebas | JUnit 4 (Android), JUnit 5 + MockMvc + Mockito (Spring Boot) |
| Cámara / OCR | CameraX, FileProvider, ML Kit Text Recognition |
| Firma | Keystore JKS + `signingConfigs` de Gradle |

---

## 4. Funcionalidades y flujos

1. **Registro de operador por RUN**
   - Normaliza `12.345.678-5` a `123456785`.
   - Valida el dígito verificador con módulo 11 antes de permitir la firma.
   - Consulta si el RUN ya existe en `registro-service`.

2. **Creación de informe**
   - Categoría, descripción, equipos, RUN del operador y evidencia.
   - Evidencia **solo con cámara** (sin galería) para cuidar la cadena de custodia.
   - OCR con ML Kit para volcar el texto de una orden de trabajo al formulario.

3. **Borradores offline**
   - Todo informe se guarda primero en Room.
   - Sin conectividad queda como **borrador** y no se envía.
   - Al recuperar la red, el usuario puede reintentar la sincronización.

4. **Sincronización idempotente**
   - Cada informe lleva un `clientId`.
   - `POST /antecedentes` crea si el `clientId` no existe y actualiza si ya existe.
   - Esto evita duplicados cuando la app reintenta el envío.

5. **Historial y resumen**
   - Lista de informes locales y remotos.
   - Resumen de informes entregados agrupados por RUN (`GET /antecedentes/resumen/por-run`).
   - Estado de conexión de ambos microservicios y configuración de URLs desde la app.

6. **Clima en terreno (API externa)**
   - Tarjeta de clima en la pantalla de Inicio.
   - Se actualiza manualmente y no bloquea ni interfiere con la sincronización propia.

---

## 5. Microservicios propios (Spring Boot + base de datos activa)

La carpeta [`backend-spring/`](backend-spring/) contiene dos microservicios independientes y un módulo `common` con utilidades compartidas:

| Servicio | Puerto | Base de datos | Responsabilidad |
|---|---|---|---|
| `registro-service` | `3001` | H2 archivo `backend-spring/data/registro.mv.db` | Registrar y validar operadores por RUN |
| `antecedentes-service` | `3002` | H2 archivo `backend-spring/data/antecedentes.mv.db` | CRUD de informes, filtros y resumen por RUN |

### Endpoints

| Método | Ruta | Descripción |
|---|---|---|
| `GET` | `/salud` | Estado público (no exige API key) |
| `GET` | `/operadores` | Lista operadores |
| `POST` | `/operadores` | Registra operador (201; 409 si existe) |
| `POST` | `/operadores/validar` | Valida RUN e indica si existe |
| `GET` | `/operadores/{run}` | Obtiene operador por RUN |
| `DELETE` | `/operadores/{run}` | Elimina operador |
| `GET` | `/antecedentes` | Lista con filtros `run`, `texto`, `soloEntregados` |
| `GET` | `/antecedentes/resumen/por-run` | Resumen de entregados por RUN |
| `GET` | `/antecedentes/{id}` | Obtiene un antecedente |
| `POST` | `/antecedentes` | Crea o actualiza por `clientId` (201/200) |
| `PUT` | `/antecedentes/{id}` | Actualiza campos enviados |
| `DELETE` | `/antecedentes/{id}` | Elimina antecedente |

### Seguridad y contrato

- Todos los endpoints salvo `/salud` exigen la cabecera **`X-Api-Key`**.
- API key de demostración: `biorsur-demo-key` (configurable con `API_KEY`).
- Límite de 240 peticiones por minuto por IP.
- Errores JSON uniformes: `{ "error": "...", "detalles": { "campo": "..." } }`.
- Cabeceras de seguridad y CORS equivalentes al backend anterior.
- Consola H2 local: `http://localhost:3001/h2-console` y `http://localhost:3002/h2-console` (JDBC URL indicada en `backend-spring/README.md`).

### Ejecución

```powershell
cd backend-spring
$env:JAVA_HOME="C:\Users\Acer\.jdks\temurin-17.0.20.1"
.\gradlew.bat bootJar --no-daemon
java -jar registro-service\build\libs\registro-service-1.0.0.jar
java -jar antecedentes-service\build\libs\antecedentes-service-1.0.0.jar
```

También se puede usar el acceso directo `Iniciar-Servicios-Bitacora.bat` del Escritorio, que compila si hace falta y levanta ambos JAR.

---

## 6. API externa consumida con Retrofit

- **API:** [Open-Meteo](https://open-meteo.com/) (clima actual, sin API key).
- **Cliente:** `RetrofitWeatherService` (`@GET("v1/forecast")`).
- **Repositorio:** `WeatherRepository`, con ubicación por defecto Santiago (`-33.4489, -70.6693`).
- **Modelo de dominio:** `WeatherInfo` + `WeatherMapper` (traduce códigos WMO a español).
- **UI:** `WeatherCard` en la pantalla de Inicio, con estados de carga, error y reintento.

Archivos principales:

```text
app/src/main/java/com/example/tracksur_biosur/data/remote/weather/
├── WeatherModels.kt          # DTOs, modelo de dominio y mapper
├── RetrofitWeatherService.kt # Interfaz Retrofit
└── WeatherRepository.kt      # Cliente Retrofit + ubicación por defecto
app/src/main/java/com/example/tracksur_biosur/ui/components/WeatherCard.kt
app/src/test/java/com/example/tracksur_biosur/data/remote/weather/WeatherMapperTest.kt
```

La API externa es independiente de los microservicios: si Open-Meteo falla, la app sigue operando, guardando en Room y sincronizando contra `3001`/`3002`.

---

## 7. Pruebas y calidad

| Suite | Cantidad | Herramientas | Comando |
|---|---|---|---|
| Android (unidad) | **23/23 OK** | JUnit 4, Gson | `.\gradlew.bat testDebugUnitTest` |
| Backend Spring Boot | **39/39 OK** | JUnit 5, MockMvc, Mockito, H2 en memoria | `.\gradlew.bat test` en `backend-spring/` |

Cobertura de las pruebas:

- **Android:** formateo y validación de RUN, resumen por RUN, URLs de servicios, payload de sincronización y mapeo de la respuesta de Open-Meteo.
- **Backend:** reglas de RUN (módulo 11), registro/validación/duplicados, CRUD de antecedentes, idempotencia por `clientId`, filtros, resumen, autenticación, errores 400/401/404/409 y JSON inválido.
- **Qué se mockea:** en las pruebas de servicio se reemplaza el repositorio JPA con Mockito para aislar reglas de negocio; en Android el mapeo se prueba con JSON real de Open-Meteo sin hacer red. Las pruebas de API usan H2 en memoria y `MockMvc`, sin mocks del controlador.

Resultados de referencia:

```text
Android:  BUILD SUCCESSFUL - 23 pruebas, 0 fallos
Spring:   BUILD SUCCESSFUL - 39 pruebas, 0 fallos
```

> Pendiente para una versión futura: reporte de cobertura con JaCoCo y pruebas instrumentadas de Compose en dispositivo.

---

## 8. APK firmado

- **Versión:** `1.9` (`versionCode 10`).
- **APK:** `C:\Users\Acer\Desktop\Bitacora-de-Servicios-v1.9.apk` (también en `app/build/outputs/apk/release/app-release.apk`).
- **Keystore:** `app/keystore/bitacora-release.jks` (JKS, alias `bitacora`).
- **Configuración:** `keystore.properties` en la raíz + `signingConfigs` y `buildTypes.release` en `app/build.gradle.kts`.
- **Documentación:** [`SIGNING.md`](SIGNING.md).
- **Evidencia gráfica:** [`docs/evidencias/firma-apk.png`](docs/evidencias/firma-apk.png).

Verificación real del APK:

```text
Verifies
Verified using v2 scheme (APK Signature Scheme v2): true
Number of signers: 1
Signer #1 certificate DN: CN=Bitacora de Servicios, OU=DSY1105, O=BioSur,
  L=Santiago, ST=Region Metropolitana, C=CL
Signer #1 certificate SHA-256 digest:
  0712fcaeabd21964e18cfa0533e88b2ed6f585114a6b261a0d4595149f2c3352
```

Instalación:

```powershell
adb install -r "C:\Users\Acer\Desktop\Bitacora-de-Servicios-v1.9.apk"
```

> Credenciales de firma de demostración académica. En producción el keystore y `keystore.properties` no deben publicarse.

---

## 9. Ejecución local

### Requisitos

- JDK 17 (`C:\Users\Acer\.jdks\temurin-17.0.20.1`).
- Android Studio + SDK 34.
- Celular Android 7.0+ (API 24+) o emulador.

### 1. Backend

```powershell
cd backend-spring
$env:JAVA_HOME="C:\Users\Acer\.jdks\temurin-17.0.20.1"
.\gradlew.bat bootJar --no-daemon
```

Levantar los dos JAR (o usar el `.bat` del Escritorio):

```powershell
java -jar registro-service\build\libs\registro-service-1.0.0.jar
java -jar antecedentes-service\build\libs\antecedentes-service-1.0.0.jar
```

Verificar:

```powershell
Invoke-RestMethod http://localhost:3001/salud
Invoke-RestMethod http://localhost:3002/salud
```

### 2. App Android

```powershell
$env:JAVA_HOME="C:\Users\Acer\.jdks\temurin-17.0.20.1"
.\gradlew.bat assembleDebug --no-daemon
```

Abrir el proyecto en Android Studio y ejecutar en el dispositivo, o instalar el APK firmado.

### 3. Conexión desde el celular

- PC y celular en la misma red WiFi.
- En la app: **Historial → Servidores → Configurar**:
  - Registro: `http://<IP-del-PC>:3001`
  - Antecedentes: `http://<IP-del-PC>:3002`
- IP detectada del PC de desarrollo: `192.168.18.91`.
- Si Windows bloquea la conexión, permitir los puertos `3001` y `3002` en el Firewall (PowerShell como administrador).

---

## 10. Estructura del repositorio

```text
TrackSur_BioSur/
├── app/                         # Aplicación Android
│   ├── keystore/                # Keystore de firma release (.jks)
│   └── src/
│       ├── main/java/...        # data, domain, ui, util
│       └── test/java/...        # 23 pruebas unitarias
├── backend-spring/              # Microservicios Spring Boot + H2
│   ├── common/                  # RUN, filtros, errores, CORS
│   ├── registro-service/        # Puerto 3001
│   └── antecedentes-service/    # Puerto 3002
├── docs/evidencias/             # Evidencia de firma del APK
├── keystore.properties          # Credenciales de firma (demo académica)
├── SIGNING.md                   # Proceso de firma paso a paso
└── README.md
```

---

## 11. Checklist de entrega (EP4/EP5)

| Requisito | Evidencia | Estado |
|---|---|---|
| App Kotlin + Compose funcional | Flujos de registro, formulario, historial, clima | ✅ |
| Microservicios en Spring Boot con BD activa | `backend-spring/` + H2 en archivo + 39 pruebas | ✅ |
| CRUD contra microservicios | Backend completo; la app crea, lista y sincroniza | 🟡 Editar/eliminar remoto desde la UI está solo en el backend |
| API externa con Retrofit en la interfaz | Open-Meteo + `WeatherCard` | ✅ |
| Pruebas unitarias | 23 Android + 39 Spring | 🟡 Falta reporte JaCoCo ≥80% |
| APK firmado con `.jks` | `Bitacora-de-Servicios-v1.9.apk` + keystore + config | ✅ |
| GitHub y Trello | Por completar por el equipo | ⛔ Pendiente |
| README con secciones y evidencia | Este documento + `SIGNING.md` + captura | ✅ |
| Defensa en vivo | Guion sugerido abajo | 🟡 Ensayar en dispositivo/emulador |

### Guion corto para la defensa

1. Abrir la app y mostrar el clima (API externa con Retrofit).
2. Levantar los dos servicios Spring Boot y mostrar `/salud`.
3. Crear un operador y validar el RUN con módulo 11.
4. Crear un informe, guardarlo como borrador y sincronizarlo.
5. Mostrar el registro en H2 (`/h2-console`) y el resumen por RUN.
6. Explicar el APK firmado y ejecutar `apksigner verify --print-certs`.
7. Mostrar una modificación en vivo (endpoint, prueba o campo de UI).

---

## 12. Notas y limitaciones conocidas

- El APK está firmado con un keystore de demostración; no usar en producción.
- El tráfico hacia los microservicios propios es HTTP en red local (la API externa usa HTTPS).
- Para la defensa, verificar la conexión del dispositivo con `adb devices` antes de comenzar.
