@echo off
rem ============================================================
rem  Gera o video comparativo dos robos (video\gerar_video.py).
rem  Basta dar dois cliques neste arquivo.
rem  Para refazer so a animacao: gerar_video.bat --render-only
rem ============================================================
setlocal EnableExtensions EnableDelayedExpansion
chcp 65001 >nul
cd /d "%~dp0"
title Gerar video comparativo dos robos

echo.
echo === Video comparativo: robo sem aprendizado x robo com aprendizado ===
echo.

rem ---------- 1. Java ----------
where java >nul 2>nul
if errorlevel 1 (
    set "JDK="
    if defined JAVA_HOME if exist "!JAVA_HOME!\bin\java.exe" set "JDK=!JAVA_HOME!"
    if not defined JDK (
        for %%F in ("%ProgramFiles%\netbeans-17\netbeans\etc\netbeans.conf" "%ProgramFiles%\NetBeans-17\netbeans\etc\netbeans.conf") do (
            if exist "%%~F" for /f "usebackq tokens=1,* delims==" %%A in (`findstr /b "netbeans_jdkhome" "%%~F"`) do set "JDK=%%~B"
        )
    )
    if not defined JDK (
        for /d %%D in ("%ProgramFiles%\Java\jdk*" "%ProgramFiles%\Eclipse Adoptium\jdk*" "%ProgramFiles%\Microsoft\jdk*" "%ProgramFiles%\Zulu\zulu*") do (
            if exist "%%~D\bin\java.exe" set "JDK=%%~D"
        )
    )
    if defined JDK set "PATH=!JDK!\bin;!PATH!"
)
where java >nul 2>nul
if errorlevel 1 (
    echo [ERRO] Java nao encontrado. Instale um JDK ou defina JAVA_HOME.
    goto :falhou
)
echo [ok] Java encontrado.

rem ---------- 2. Python ----------
set "PY="
for %%P in (python py) do (
    if not defined PY (
        %%P -c "import sys" >nul 2>nul && set "PY=%%P"
    )
)
if not defined PY (
    for %%P in ("%USERPROFILE%\anaconda3\python.exe" "%USERPROFILE%\miniconda3\python.exe" "%LOCALAPPDATA%\anaconda3\python.exe" "%LOCALAPPDATA%\miniconda3\python.exe" "%ProgramData%\anaconda3\python.exe" "%ProgramData%\miniconda3\python.exe") do (
        if not defined PY if exist "%%~P" set "PY=%%~P"
    )
)
if not defined PY (
    for /d %%D in ("%LOCALAPPDATA%\Programs\Python\Python3*") do (
        if exist "%%~D\python.exe" set "PY=%%~D\python.exe"
    )
)
if not defined PY (
    echo [ERRO] Python nao encontrado. Instale em https://www.python.org/downloads/
    echo        marcando a opcao "Add python.exe to PATH" e rode este arquivo de novo.
    goto :falhou
)
echo [ok] Python encontrado: !PY!

rem ---------- 3. Bibliotecas do script ----------
"!PY!" -c "import PIL, imageio_ffmpeg" >nul 2>nul
if errorlevel 1 (
    echo [..] Instalando pillow e imageio-ffmpeg ^(so na primeira vez^)...
    "!PY!" -m pip install --user --quiet pillow imageio-ffmpeg
    "!PY!" -c "import PIL, imageio_ffmpeg" >nul 2>nul
    if errorlevel 1 (
        echo [ERRO] Nao foi possivel instalar as bibliotecas. Verifique a internet.
        goto :falhou
    )
)
echo [ok] Bibliotecas prontas.

rem ---------- 4. Classes compiladas (pasta bin) ----------
if exist "build\classes\robo\Robo.class" (
    xcopy /e /i /d /q /y "build\classes" "bin" >nul
)
if not exist "bin\robo\Robo.class" (
    where javac >nul 2>nul
    if errorlevel 1 (
        echo [ERRO] Codigo ainda nao compilado. Abra o projeto no NetBeans,
        echo        clique em Run uma vez e rode este arquivo de novo.
        goto :falhou
    )
)
echo [ok] Classes compiladas prontas.

rem ---------- 5. Gerar o video ----------
echo.
echo [..] Executando os robos e montando a animacao (menos de 1 minuto)...
"!PY!" video\gerar_video.py %*
if errorlevel 1 (
    echo [ERRO] O script terminou com erro. Veja as mensagens acima.
    goto :falhou
)

echo.
echo [ok] Pronto! Video em video\saida\comparacao_robos.mp4
if exist "video\saida\comparacao_robos.mp4" start "" "video\saida\comparacao_robos.mp4"
echo.
pause
exit /b 0

:falhou
echo.
pause
exit /b 1
