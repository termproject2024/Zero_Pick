@echo off
setlocal enabledelayedexpansion

REM Waste Management System - Start All Servers
REM Starts both backend and AI servers together

echo Starting Waste Management System...
echo ==================================

REM 1. Check required files
echo Checking required files...

REM Check Node.js
node --version >nul 2>&1
if errorlevel 1 (
    echo ERROR: Node.js is not installed. Please install Node.js.
    pause
    exit /b 1
)

REM Check Python
python --version >nul 2>&1
if errorlevel 1 (
    echo ERROR: Python is not installed. Please install Python.
    pause
    exit /b 1
)

REM Check required files
set "required_files=server.js package.json ai\ai-server-pytorch.py ai\requirements-ai.txt ai\ai-config.json"
for %%f in (%required_files%) do (
    if not exist "%%f" (
        echo ERROR: Required file not found: %%f
        pause
        exit /b 1
    )
)

echo OK: All required files found.

REM 2. Check AI model file
echo Checking AI model file...
if not exist "ai\best.pt" (
    echo WARNING: AI model file (ai\best.pt) not found.
    echo AI analysis will not be available, but server will run.
    set "AI_AVAILABLE=false"
) else (
    echo OK: AI model file found.
    set "AI_AVAILABLE=true"
)

REM 3. Check Node.js dependencies
echo Checking Node.js dependencies...
if not exist "node_modules" (
    echo WARNING: node_modules folder not found.
    npm --version >nul 2>&1
    if not errorlevel 1 (
        echo Installing dependencies with npm...
        npm install
        if errorlevel 1 (
            echo ERROR: npm install failed
            pause
            exit /b 1
        )
    ) else (
        echo WARNING: npm not found. Please install dependencies manually.
        echo Required packages: express, cors, body-parser, multer, mysql2, axios, dotenv, bcrypt
    )
) else (
    echo OK: Node.js dependencies found.
)

REM 4. Setup Python virtual environment
echo Setting up Python environment...
if not exist "ai_env" (
    echo Creating Python virtual environment...
    python -m venv ai_env
    if errorlevel 1 (
        echo ERROR: Failed to create virtual environment
        pause
        exit /b 1
    )
)

REM Activate virtual environment
call ai_env\Scripts\activate.bat
if errorlevel 1 (
    echo ERROR: Failed to activate virtual environment
    pause
    exit /b 1
)

REM Install Python dependencies
if "%AI_AVAILABLE%"=="true" (
    echo Installing Python dependencies...
    pip install -r ai\requirements-ai.txt
    if errorlevel 1 (
        echo ERROR: Failed to install Python dependencies
        pause
        exit /b 1
    )
)

echo OK: Python environment ready.

REM 5. Check ports
echo Checking ports...
set "BACKEND_PORT=3000"
set "AI_PORT=8000"

REM Check if ports are in use
netstat -an | findstr ":%BACKEND_PORT% " | findstr "LISTENING" >nul
if not errorlevel 1 (
    echo WARNING: Port %BACKEND_PORT% is already in use.
    echo Please close existing processes or use different port.
)

netstat -an | findstr ":%AI_PORT% " | findstr "LISTENING" >nul
if not errorlevel 1 (
    echo WARNING: Port %AI_PORT% is already in use.
    echo Please close existing processes or use different port.
)

REM 6. Check environment file
echo Checking environment file...
if not exist ".env" (
    echo WARNING: .env file not found.
    echo Will run with default settings.
    echo Database connection may have issues.
)

REM 7. Start servers
echo.
echo Starting servers...
echo ==================================

REM Start AI server (only if model is available)
if "%AI_AVAILABLE%"=="true" (
    echo Starting AI server... (Port: %AI_PORT%)
    cd ai
    start "AI Server" /min python ai-server-pytorch.py
    cd ..
    
    REM Wait for AI server to start
    timeout /t 3 /nobreak >nul
    echo OK: AI server started.
) else (
    echo WARNING: Skipping AI server (no model found).
)

REM Start backend server
echo Starting backend server... (Port: %BACKEND_PORT%)
start "Backend Server" /min node server.js

REM Wait for backend server to start
timeout /t 2 /nobreak >nul
echo OK: Backend server started.

REM 8. Check server status
echo.
echo Checking server status...
timeout /t 2 /nobreak >nul

REM Test backend server connection
curl -s http://localhost:%BACKEND_PORT% >nul 2>&1
if not errorlevel 1 (
    echo OK: Backend server connected
) else (
    echo WARNING: Backend server connection failed
)

REM Test AI server connection (if AI is running)
if "%AI_AVAILABLE%"=="true" (
    curl -s http://localhost:%AI_PORT%/health >nul 2>&1
    if not errorlevel 1 (
        echo OK: AI server connected
    ) else (
        echo WARNING: AI server connection failed
    )
)

REM 9. Display execution info
echo.
echo SUCCESS: Servers started successfully!
echo ==================================
echo Backend Server: http://localhost:%BACKEND_PORT%
if "%AI_AVAILABLE%"=="true" (
    echo AI Server: http://localhost:%AI_PORT%
)
echo.
echo Running processes:
echo   - Backend Server: Running in Backend Server window
if "%AI_AVAILABLE%"=="true" (
    echo   - AI Server: Running in AI Server window
)
echo.
echo To stop servers: Close each server window or close this window
echo ==================================

REM 10. Wait for user input
echo.
echo Servers are running in background.
echo You can close this window and servers will continue running.
echo.
echo To stop servers:
echo 1. Close each server window, or
echo 2. End node.exe and python.exe processes in Task Manager
echo.
pause
