@echo off
chcp 65001 >nul
REM PyTorch AI Server Start Script (Windows)

echo Starting PyTorch AI Server...

REM Check if Python is installed
python --version >nul 2>&1
if errorlevel 1 (
    echo ERROR: Python is not installed or not in PATH
    echo Please install Python 3.7+ and add it to your PATH
    pause
    exit /b 1
)

REM Check model file
if not exist "ai\best.pt" (
    echo ERROR: Model file not found: ai\best.pt
    echo Please place the model file in the ai folder.
    pause
    exit /b 1
)

REM Check and create Python virtual environment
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
echo Activating virtual environment...
call ai_env\Scripts\activate.bat
if errorlevel 1 (
    echo ERROR: Failed to activate virtual environment
    pause
    exit /b 1
)

REM Upgrade pip first
echo Upgrading pip...
python -m pip install --upgrade pip

REM Install dependencies with UTF-8 encoding
echo Installing required packages...
set PYTHONIOENCODING=utf-8
pip install -r ai\requirements-ai.txt
if errorlevel 1 (
    echo ERROR: Failed to install dependencies
    echo Please check the requirements-ai.txt file and try again
    pause
    exit /b 1
)

REM Start AI server
echo Starting AI server...
cd ai
python ai-server-pytorch.py
if errorlevel 1 (
    echo ERROR: Failed to start AI server
    echo Please check the ai-server-pytorch.py file for errors
    pause
    exit /b 1
)

pause