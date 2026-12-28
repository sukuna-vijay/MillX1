@echo off
setlocal enabledelayedexpansion
title MillX Launcher

echo ==================================================
echo   MillX Smart Rice Mill - Starting Website & API
echo ==================================================
echo.

:: 1. Locate Node.js
set "NODE_BIN="
where node >nul 2>nul
if %errorlevel%==0 (
    for /f "delims=" %%i in ('where node') do set "NODE_BIN=%%i"
) else if exist "%LOCALAPPDATA%\Programs\nodejs\node.exe" (
    set "NODE_BIN=%LOCALAPPDATA%\Programs\nodejs\node.exe"
    set "PATH=%LOCALAPPDATA%\Programs\nodejs;%PATH%"
) else if exist "C:\Program Files\nodejs\node.exe" (
    set "NODE_BIN=C:\Program Files\nodejs\node.exe"
    set "PATH=C:\Program Files\nodejs;%PATH%"
)

if "%NODE_BIN%"=="" (
    echo [ERROR] Node.js not found. Please install Node.js LTS.
    pause
    exit /b 1
)
echo [OK] Node.js: "%NODE_BIN%"

:: 2. Verify MySQL on port 3306
powershell -NoProfile -Command "if (Test-NetConnection -ComputerName 127.0.0.1 -Port 3306 -InformationLevel Quiet) { exit 0 } else { exit 1 }"
if %errorlevel% neq 0 (
    echo [INFO] MySQL port 3306 is not listening. Attempting to start MySQL...
    if exist "C:\xampp\mysql\bin\mysqld.exe" (
        start "MillX MySQL" /min "C:\xampp\mysql\bin\mysqld.exe" --defaults-file="C:\xampp\mysql\bin\my.ini"
        timeout /t 4 /nobreak >nul
    ) else (
        net start mysql >nul 2>nul
    )
    powershell -NoProfile -Command "if (Test-NetConnection -ComputerName 127.0.0.1 -Port 3306 -InformationLevel Quiet) { exit 0 } else { exit 1 }"
    if !errorlevel! neq 0 (
        echo [ERROR] MySQL server is not running on port 3306. Please start MySQL and retry.
        pause
        exit /b 1
    )
)
echo [OK] MySQL database server is running (port 3306).

:: 3. Verify PHP Backend on port 80 (reuse existing Apache/PHP or start PHP built-in server)
powershell -NoProfile -Command "try { $r = Invoke-WebRequest -Uri 'http://127.0.0.1/millx_api/test_host.php' -UseBasicParsing -TimeoutSec 3; if ($r.StatusCode -eq 200) { exit 0 } else { exit 1 } } catch { exit 1 }"
if %errorlevel% neq 0 (
    echo [INFO] Backend not responding on port 80. Attempting to start existing backend...
    if exist "C:\xampp\apache\bin\httpd.exe" (
        start "MillX Apache" /min "C:\xampp\apache\bin\httpd.exe"
        timeout /t 3 /nobreak >nul
    ) else if exist "C:\xampp\php\php.exe" (
        start "MillX PHP API" /min "C:\xampp\php\php.exe" -S 0.0.0.0:80 -t "D:\MillX\backend"
        timeout /t 2 /nobreak >nul
    ) else (
        where php >nul 2>nul
        if !errorlevel!==0 (
            start "MillX PHP API" /min php -S 0.0.0.0:80 -t "D:\MillX\backend"
            timeout /t 2 /nobreak >nul
        )
    )
    powershell -NoProfile -Command "try { $r = Invoke-WebRequest -Uri 'http://127.0.0.1/millx_api/test_host.php' -UseBasicParsing -TimeoutSec 3; if ($r.StatusCode -eq 200) { exit 0 } else { exit 1 } } catch { exit 1 }"
    if !errorlevel! neq 0 (
        echo [ERROR] Could not reach PHP backend at http://127.0.0.1/millx_api/test_host.php.
        pause
        exit /b 1
    )
)
echo [OK] MillX PHP Backend is running at http://127.0.0.1/millx_api/

:: 4. Ensure dependencies exist
cd /d "D:\MillX-Web"
if not exist "node_modules" (
    echo [INFO] Installing frontend dependencies...
    call npm.cmd install
    if %errorlevel% neq 0 (
        echo [ERROR] npm install failed.
        pause
        exit /b 1
    )
)

:: 5. Prevent duplicate Vite server on port 5173
powershell -NoProfile -Command "if (Test-NetConnection -ComputerName 127.0.0.1 -Port 5173 -InformationLevel Quiet) { exit 0 } else { exit 1 }"
if %errorlevel%==0 (
    echo [OK] MillX Website is already running at http://localhost:5173/
    start "" "http://localhost:5173/"
    exit /b 0
)

:: 6. Start Vite dev server
echo [INFO] Starting MillX Website server on http://localhost:5173/ ...
start "MillX Website (Vite)" cmd /k "cd /d D:\MillX-Web && "%NODE_BIN%" node_modules\vite\bin\vite.js --host --port 5173"

:: 7. Wait until website responds
set "READY=0"
for /l %%i in (1,1,20) do (
    powershell -NoProfile -Command "try { $r = Invoke-WebRequest -Uri 'http://localhost:5173/' -UseBasicParsing -TimeoutSec 2; if ($r.StatusCode -eq 200) { exit 0 } else { exit 1 } } catch { exit 1 }"
    if !errorlevel!==0 (
        set "READY=1"
        goto :open_browser
    )
    timeout /t 1 /nobreak >nul
)

:open_browser
if "%READY%"=="1" (
    echo [OK] MillX Website is ready! Opening http://localhost:5173/ ...
    start "" "http://localhost:5173/"
) else (
    echo [ERROR] Website did not respond on http://localhost:5173/ within 20 seconds.
    pause
    exit /b 1
)

exit /b 0
