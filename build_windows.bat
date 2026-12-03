@echo off
echo ============================================
echo  Compilando JogoFPS (Java + LWJGL OpenGL)
echo ============================================
call mvn clean package
if %ERRORLEVEL% NEQ 0 (
    echo [ERRO] Falha na compilacao Maven. Verifique se JDK e Maven estao instalados.
    pause
    exit /b 1
)

if not exist Executavel mkdir Executavel
copy /Y target\JogoFPS.jar Executavel\JogoFPS.jar
xcopy /E /I /Y assets Executavel\assets
xcopy /E /I /Y shaders Executavel\shaders

echo.
echo [OK] Build concluido em Executavel\JogoFPS.jar!
echo Para jogar agora, execute run_windows.bat ou gere o .exe com build_exe_jpackage.bat
pause
