# Firma del APK – Bitácora de Servicios

Este documento describe cómo se genera el APK release firmado de la entrega DSY1105.

## 1. Archivos de firma

| Archivo | Ubicación | Descripción |
|---|---|---|
| Keystore | `app/keystore/bitacora-release.jks` | Almacén JKS con la clave privada |
| Credenciales | `keystore.properties` | Ruta, contraseñas y alias (demostración académica) |
| Configuración Gradle | `app/build.gradle.kts` | `signingConfigs.release` + `buildTypes.release` |

Contenido de `keystore.properties`:

```properties
storeFile=app/keystore/bitacora-release.jks
storePassword=biorsur2026
keyAlias=bitacora
keyPassword=biorsur2026
```

> **Advertencia:** son credenciales de demostración para el encargo. En un proyecto real, `keystore.properties` y el `.jks` se excluyen del repositorio y se inyectan por variables de entorno o CI.

## 2. Crear el keystore (ya ejecutado)

```powershell
$env:JAVA_HOME="C:\Users\Acer\.jdks\temurin-17.0.20.1"
& "$env:JAVA_HOME\bin\keytool.exe" -genkeypair -v `
  -keystore "app\keystore\bitacora-release.jks" `
  -storetype JKS -alias bitacora -keyalg RSA -keysize 2048 -validity 10000 `
  -storepass biorsur2026 -keypass biorsur2026 `
  -dname "CN=Bitacora de Servicios, OU=DSY1105, O=BioSur, L=Santiago, ST=Region Metropolitana, C=CL"
```

Verificar el contenido:

```powershell
& "$env:JAVA_HOME\bin\keytool.exe" -list -v `
  -keystore "app\keystore\bitacora-release.jks" -storepass biorsur2026
```

## 3. Configuración en Gradle

`app/build.gradle.kts` carga `keystore.properties` desde la raíz y define:

```kotlin
signingConfigs {
    create("release") {
        storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
        storePassword = keystoreProperties.getProperty("storePassword")
        keyAlias = keystoreProperties.getProperty("keyAlias")
        keyPassword = keystoreProperties.getProperty("keyPassword")
    }
}

buildTypes {
    release {
        signingConfig = signingConfigs.getByName("release")
        isMinifyEnabled = false
        // ...
    }
}
```

## 4. Generar el APK

```powershell
$env:JAVA_HOME="C:\Users\Acer\.jdks\temurin-17.0.20.1"
.\gradlew.bat assembleRelease --no-daemon --console=plain
```

Salida:

```text
app/build/outputs/apk/release/app-release.apk
```

Copia de entrega:

```text
C:\Users\Acer\Desktop\Bitacora-de-Servicios-v1.9.apk
```

## 5. Verificar la firma

```powershell
& "C:\Users\Acer\AppData\Local\Android\Sdk\build-tools\36.0.0\apksigner.bat" `
  verify --print-certs "C:\Users\Acer\Desktop\Bitacora-de-Servicios-v1.9.apk"
```

Resultado obtenido:

```text
Verifies
Verified using v2 scheme (APK Signature Scheme v2): true
Number of signers: 1
Signer #1 certificate DN: CN=Bitacora de Servicios, OU=DSY1105, O=BioSur,
  L=Santiago, ST=Region Metropolitana, C=CL
Signer #1 certificate SHA-256 digest:
  0712fcaeabd21964e18cfa0533e88b2ed6f585114a6b261a0d4595149f2c3352
```

## 6. Instalar

```powershell
adb install -r "C:\Users\Acer\Desktop\Bitacora-de-Servicios-v1.9.apk"
```

Si `adb` no detecta el celular:

1. Activar **Opciones de desarrollador** y **Depuración USB**.
2. Aceptar la huella RSA en el dispositivo.
3. Probar otro cable/puerto USB o `adb kill-server` + `adb start-server`.
4. Alternativa: copiar el APK al celular e instalarlo manualmente habilitando “Instalar apps desconocidas”.

## 7. Evidencia

La captura de la verificación está en:

```text
docs/evidencias/firma-apk.png
```

Incluye la salida real de `apksigner` y `keytool`, además del nombre y tamaño del APK de entrega.

## 8. Actualizar sobre una versión anterior (conflicto de firma)

Si al instalar la v1.9 sobre una version previa aparece **"no se instalo la app debido a un conflicto con un paquete"**, la causa es que la version instalada estaba firmada con otra clave (tipicamente la clave **debug** de Android Studio) y la nueva usa el keystore **release** (`.jks`). Android exige la misma firma para actualizar; no es un defecto del APK.

### Opcion A - Instalacion limpia (recomendada para la entrega)

1. Abrir la version anterior y sincronizar los borradores pendientes.
2. Desinstalar la app: **Ajustes > Aplicaciones > Bitacora de Servicios > Desinstalar**.
3. Instalar `Bitacora-de-Servicios-v1.9.apk` (la firmada con `.jks`).

Pierde solo los datos locales de Room; los registros sincronizados siguen en H2.

Por USB, el equivalente es:

```powershell
adb uninstall com.example.tracksur_biosur
adb install "C:\Users\Acer\Desktop\Bitacora-de-Servicios-v1.9.apk"
```

### Opcion B - Conservar datos (solo si la version previa se firmo en este PC)

Re-firmar una copia con la misma clave debug permite instalarla como actualizacion:

```powershell
$env:JAVA_HOME="C:\Users\Acer\.jdks\temurin-17.0.20.1"
& "C:\Users\Acer\AppData\Local\Android\Sdk\build-tools\36.0.0\apksigner.bat" sign `
  --ks "$env:USERPROFILE\.android\debug.keystore" `
  --ks-key-alias androiddebugkey --ks-pass pass:android --key-pass pass:android `
  "C:\Users\Acer\Desktop\Bitacora-de-Servicios-v1.9-actualizacion-debug.apk"
```

Si la version instalada se compilo en otro equipo (otra clave debug), seguira fallando: usar la Opcion A.

> La copia `actualizacion-debug` es solo para pruebas locales. El APK de la rubrica y la defensa es siempre `Bitacora-de-Servicios-v1.9.apk`, firmado con el `.jks`. Para volver a ese APK despues de la copia debug hay que desinstalar de nuevo.
