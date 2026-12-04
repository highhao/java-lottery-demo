@echo off
setlocal
cd /d "%~dp0.."
set "SPRING_PROFILES_ACTIVE=demo"
if not defined Q2_BACKEND_PORT set "Q2_BACKEND_PORT=8081"
if not defined Q2_FRONTEND_PORT set "Q2_FRONTEND_PORT=5174"
set "SERVER_PORT=%Q2_BACKEND_PORT%"
set "VITE_BACKEND_TARGET=http://127.0.0.1:%Q2_BACKEND_PORT%"
where java >nul 2>&1 || (echo Java 17 is required. & pause & exit /b 1)
where mvn.cmd >nul 2>&1
if errorlevel 1 (
    for /d %%I in ("%ProgramFiles%\JetBrains\IntelliJ IDEA*") do (
        if exist "%%~fI\plugins\maven\lib\maven3\bin\mvn.cmd" set "PATH=%%~fI\plugins\maven\lib\maven3\bin;%PATH%"
    )
)
where mvn.cmd >nul 2>&1 || (echo Maven not found. Install Maven and add it to PATH. & pause & exit /b 1)
where npm.cmd >nul 2>&1 || (echo Node.js and npm are required. & pause & exit /b 1)
echo PostgreSQL must be running.
echo Defaults: localhost:5432, database lottery; configure DB_URL, DB_USER and DB_PASSWORD if needed.
if not exist "frontend\node_modules\" (
    echo Installing frontend dependencies...
    call npm.cmd ci --prefix frontend --include=dev --no-audit --no-fund
    if errorlevel 1 (echo Frontend dependency installation failed. & pause & exit /b 1)
) else (
    echo Checking installed frontend dependencies...
    call npm.cmd ls --prefix frontend --depth=0 --include=dev --omit=optional >nul 2>&1
    if errorlevel 1 (echo Dependencies are incomplete or outdated. Stop frontend processes, then run npm ci in frontend. & pause & exit /b 1)
)
if not exist "frontend\node_modules\.bin\vite.cmd" (echo Vite was not installed. Check npm configuration and retry. & pause & exit /b 1)
echo Starting backend and frontend in separate windows...
if "%DEMO_HEADLESS%"=="1" (
    start "" /B /D "%~dp0..\backend" cmd /c call mvn.cmd spring-boot:run
    start "" /B /D "%~dp0..\frontend" cmd /c call npm.cmd run dev -- --host 127.0.0.1 --port %Q2_FRONTEND_PORT% --strictPort
    exit /b 0
)
start "Lottery Backend" /D "%~dp0..\backend" cmd /k call mvn.cmd spring-boot:run
start "Lottery Frontend" /D "%~dp0..\frontend" cmd /k call npm.cmd run dev -- --host 127.0.0.1 --port %Q2_FRONTEND_PORT% --strictPort
echo Open http://localhost:%Q2_FRONTEND_PORT% after both services start.
echo Close both service windows to stop them.
pause
