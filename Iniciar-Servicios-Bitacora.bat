@echo off
setlocal
title Microservicios Spring Boot - Bitacora de Servicios
chcp 65001 >nul
set "ROOT=%~dp0"
if not exist "%ROOT%backend-spring" set "ROOT=C:\Users\Acer\Desktop\TrackSur_BioSur-master (3)\TrackSur_BioSur-master\"
set "BACKEND=%ROOT%backend-spring"
set "JAVA_HOME=C:\Users\Acer\.jdks\temurin-17.0.20.1"
set "JAVA=%JAVA_HOME%\bin\java.exe"

if exist "%JAVA%" goto :java_ok
set "JAVA=java"
where java >nul 2>nul
if errorlevel 1 goto :sin_java

:java_ok
if exist "%BACKEND%\registro-service\build\libs\registro-service-1.0.0.jar" goto :jars_ok
echo.
echo No se encontraron los JAR. Compilando con Gradle...
pushd "%BACKEND%"
set "PATH=%JAVA_HOME%\bin;%PATH%"
call gradlew.bat bootJar --no-daemon --console=plain
if errorlevel 1 goto :build_error
popd

:jars_ok
echo.
echo ============================================
echo   Microservicios Spring Boot - Bitacora
echo ============================================
echo.
echo   Registro:      http://localhost:3001
echo   Antecedentes:  http://localhost:3002
echo   API key:       biorsur-demo-key
echo.
echo   Desde el celular usa la IP de este PC:
echo     http://192.168.18.91:3001
echo     http://192.168.18.91:3002
echo.
echo   Las ventanas de los servicios quedan minimizadas.
echo   Para detenerlos ejecuta Detener-Servicios-Bitacora.bat
echo ============================================
echo.

rem Libera los puertos si quedaron procesos anteriores.
for /f "tokens=5" %%P in ('netstat -ano ^| findstr /R /C:":3001 .*LISTENING"') do taskkill /F /PID %%P >nul 2>&1
for /f "tokens=5" %%P in ('netstat -ano ^| findstr /R /C:":3002 .*LISTENING"') do taskkill /F /PID %%P >nul 2>&1

start "Registro 3001" /min /d "%BACKEND%" "%JAVA%" -jar "%BACKEND%\registro-service\build\libs\registro-service-1.0.0.jar"
start "Antecedentes 3002" /min /d "%BACKEND%" "%JAVA%" -jar "%BACKEND%\antecedentes-service\build\libs\antecedentes-service-1.0.0.jar"

echo Esperando que los servicios inicien...
timeout /t 12 /nobreak >nul

powershell -NoProfile -Command "try { $r=Invoke-RestMethod http://localhost:3001/salud -TimeoutSec 5; Write-Host ('  Registro OK      : ' + $r.estado + ' | operadores=' + $r.operadores) } catch { Write-Host '  Registro         : aun no responde (revisa la ventana minimizada)' }; try { $r=Invoke-RestMethod http://localhost:3002/salud -TimeoutSec 5; Write-Host ('  Antecedentes OK  : ' + $r.estado + ' | antecedentes=' + $r.antecedentes) } catch { Write-Host '  Antecedentes     : aun no responde (revisa la ventana minimizada)' }"

echo.
echo Servicios iniciados. Deja este equipo y la WiFi activos durante la prueba.
pause
exit /b 0

:build_error
popd
echo.
echo [ERROR] Fallo la compilacion del backend Spring Boot.
echo Revisa el mensaje anterior. Tambien puedes ejecutar:
echo   cd /d "%BACKEND%"
echo   gradlew.bat bootJar
pause
exit /b 1

:sin_java
echo.
echo [ERROR] No se encontro Java 17.
echo Instala el JDK o ajusta JAVA_HOME en este archivo:
echo   %JAVA_HOME%
pause
exit /b 1
