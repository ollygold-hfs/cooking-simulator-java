@echo off
setlocal
cd /d "%~dp0"

echo Starting Cooking Simulator...
echo (the first run downloads libGDX and may take a minute)
echo.

call gradlew.bat run %*
if errorlevel 1 (
    echo.
    echo The game exited with an error. Copy the text above if you need help.
    pause
)
