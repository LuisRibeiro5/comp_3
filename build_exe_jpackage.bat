
@echo off
setlocal

cd /d "%~dp0"

echo =========================================================
echo   GERANDO EXECUTAVEL WINDOWS - JOGOFPS
echo =========================================================

REM Configurar JDK
if not defined JAVA_HOME set "JAVA_HOME=C:\Program Files\Java\jdk-25"
set "PATH=%JAVA_HOME%\bin;%PATH%"

if not exist "%JAVA_HOME%\bin\jpackage.exe" (
    echo ERRO: jpackage nao encontrado.
    pause
    exit /b 1
)

REM Compilar o projeto
echo.
echo [1/5] Compilando projeto com Maven...
call mvn clean package

if errorlevel 1 (
    echo ERRO: compilacao Maven falhou.
    pause
    exit /b 1
)

REM Verificar JAR final
if not exist "target\JogoFPS.jar" (
    echo ERRO: target\JogoFPS.jar nao foi encontrado.
    pause
    exit /b 1
)

REM Criar pasta temporaria contendo somente o JAR final
echo.
echo [2/5] Preparando arquivos...
if exist "dist_input" rmdir /S /Q "dist_input"
mkdir "dist_input"

copy /Y "target\JogoFPS.jar" "dist_input\JogoFPS.jar"

if errorlevel 1 (
    echo ERRO ao copiar o JAR.
    pause
    exit /b 1
)

REM Remover executavel anterior
echo.
echo [3/5] Removendo versao anterior...
if exist "Executavel\JogoFPS" rmdir /S /Q "Executavel\JogoFPS"

if not exist "Executavel" mkdir "Executavel"

REM Gerar aplicativo com runtime proprio
echo.
echo [4/5] Gerando executavel e runtime Java...

"%JAVA_HOME%\bin\jpackage.exe" ^
  --type app-image ^
  --name JogoFPS ^
  --input "dist_input" ^
  --main-jar JogoFPS.jar ^
  --main-class main.Main3D ^
  --dest "Executavel" ^
  --win-console ^
  --verbose

if errorlevel 1 (
    echo ERRO: jpackage falhou.
    pause
    exit /b 1
)

REM Copiar recursos do jogo
echo.
echo [5/5] Copiando assets e shaders...

if exist "assets" (
    xcopy /E /I /Y "assets" "Executavel\JogoFPS\assets"
)

if exist "shaders" (
    xcopy /E /I /Y "shaders" "Executavel\JogoFPS\shaders"
)

echo.
echo =========================================================
echo   EXECUTAVEL GERADO!
echo =========================================================
echo.
echo Local: Executavel\JogoFPS\JogoFPS.exe
echo.
echo O console foi habilitado para diagnostico.
echo.
pause
