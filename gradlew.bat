@echo off
setlocal enabledelayedexpansion

title Gradle Build

set DIRNAME=%~dp0
if "%DIRNAME%" == "" set DIRNAME=.
set APP_HOME=%DIRNAME%

set GRADLE_VERSION=8.7
set GRADLE_DIST_NAME=gradle-%GRADLE_VERSION%-bin
set GRADLE_DIR=%USERPROFILE%\.gradle\wrapper\dists\%GRADLE_DIST_NAME%

rem 1. Check if Gradle is installed globally on system
where gradle >nul 2>nul
if %ERRORLEVEL% equ 0 (
    gradle %*
    exit /b %ERRORLEVEL%
)

rem 2. Check if Gradle is already extracted in user home dists
if exist "%GRADLE_DIR%\gradle-%GRADLE_VERSION%\bin\gradle.bat" (
    call "%GRADLE_DIR%\gradle-%GRADLE_VERSION%\bin\gradle.bat" %*
    exit /b !ERRORLEVEL!
)

for /d %%D in ("%GRADLE_DIR%\*") do (
    if exist "%%D\gradle-%GRADLE_VERSION%\bin\gradle.bat" (
        call "%%D\gradle-%GRADLE_VERSION%\bin\gradle.bat" %*
        exit /b !ERRORLEVEL!
    )
    if exist "%%D\bin\gradle.bat" (
        call "%%D\bin\gradle.bat" %*
        exit /b !ERRORLEVEL!
    )
)

rem 3. Download and extract Gradle 8.7
echo [OptimizatorServer] Загрузка и подготовка Gradle %GRADLE_VERSION%...
if not exist "%GRADLE_DIR%" mkdir "%GRADLE_DIR%"

powershell -NoProfile -ExecutionPolicy Bypass -Command ^
  "[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; " ^
  "$zipPath = '%GRADLE_DIR%\gradle-%GRADLE_VERSION%-bin.zip'; " ^
  "if (-not (Test-Path $zipPath)) { " ^
  "  Write-Host 'Скачивание дистрибутива Gradle %GRADLE_VERSION%...'; " ^
  "  (New-Object Net.WebClient).DownloadFile('https://services.gradle.org/distributions/gradle-%GRADLE_VERSION%-bin.zip', $zipPath); " ^
  "} " ^
  "Write-Host 'Распаковка Gradle %GRADLE_VERSION%...'; " ^
  "Expand-Archive -Path $zipPath -DestinationPath '%GRADLE_DIR%' -Force; " ^
  "if (Test-Path $zipPath) { Remove-Item $zipPath -Force }"

if exist "%GRADLE_DIR%\gradle-%GRADLE_VERSION%\bin\gradle.bat" (
    call "%GRADLE_DIR%\gradle-%GRADLE_VERSION%\bin\gradle.bat" %*
    exit /b !ERRORLEVEL!
)

for /d %%D in ("%GRADLE_DIR%\*") do (
    if exist "%%D\gradle-%GRADLE_VERSION%\bin\gradle.bat" (
        call "%%D\gradle-%GRADLE_VERSION%\bin\gradle.bat" %*
        exit /b !ERRORLEVEL!
    )
    if exist "%%D\bin\gradle.bat" (
        call "%%D\bin\gradle.bat" %*
        exit /b !ERRORLEVEL!
    )
)

echo ОШИБКА: Не удалось установить или запустить Gradle %GRADLE_VERSION%.
exit /b 1
