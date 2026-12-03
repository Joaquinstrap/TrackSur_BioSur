@echo off
setlocal
title Detener Microservicios - Bitacora de Servicios
chcp 65001 >nul

echo Deteniendo servicios de los puertos 3001 y 3002...

for /f "tokens=5" %%P in ('netstat -ano ^| findstr /R /C:":3001 .*LISTENING"') do (
    taskkill /F /PID %%P >nul 2>&1
    echo   Puerto 3001 detenido (PID %%P)
)

for /f "tokens=5" %%P in ('netstat -ano ^| findstr /R /C:":3002 .*LISTENING"') do (
    taskkill /F /PID %%P >nul 2>&1
    echo   Puerto 3002 detenido (PID %%P)
)

echo.
echo Listo.
pause
exit /b 0
