@echo off
cd /d "%~dp0Executavel"
if not exist JogoFPS.jar (
    echo [AVISO] JogoFPS.jar nao encontrado. Execute build_windows.bat primeiro.
    pause
    exit /b 1
)
java -jar JogoFPS.jar
