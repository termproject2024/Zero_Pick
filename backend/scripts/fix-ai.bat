@echo off
chcp 65001 >nul
REM AI Setup Fix Script for Windows

echo ========================================
echo AI Server Setup Fix Script
echo ========================================

REM Check if Python is installed
echo Checking Python installation...
python --version
if errorlevel 1 (
    echo ERROR: Python is not installed or not in PATH
    echo Please install Python 3.7+ from https://python.org
    pause
    exit /b 1
)

REM Remove existing virtual environment if it exists
if exist "ai_env" (
    echo Removing existing virtual environment...
    rmdir /s /q ai_env
)

REM Create new virtual environment
echo Creating new virtual environment...
python -m venv ai_env
if errorlevel 1 (
    echo ERROR: Failed to create virtual environment
    pause
    exit /b 1
)

REM Activate virtual environment
echo Activating virtual environment...
call ai_env\Scripts\activate.bat

REM Upgrade pip
echo Upgrading pip...
python -m pip install --upgrade pip

REM Install packages one by one to avoid encoding issues
echo Installing packages individually...

echo Installing torch...
pip install torch>=1.9.0

echo Installing torchvision...
pip install torchvision>=0.10.0

echo Installing Pillow...
pip install Pillow>=8.0.0

echo Installing Flask...
pip install Flask>=2.0.0

echo Installing Flask-CORS...
pip install Flask-CORS>=3.0.0

echo Installing numpy...
pip install numpy>=1.21.0

echo Installing opencv-python...
pip install opencv-python>=4.5.0

echo Installing ultralytics...
pip install ultralytics>=8.0.0

echo Installing requests...
pip install requests>=2.25.0

echo Installing python-dotenv...
pip install python-dotenv>=0.19.0

echo.
echo ========================================
echo Setup completed successfully!
echo ========================================
echo.
echo You can now run the AI server using:
echo   scripts\start-ai-server.bat
echo.
pause
